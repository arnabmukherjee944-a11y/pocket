package in.pocket.local;

import java.time.*;
import java.util.*;
import java.util.regex.*;
import java.text.NumberFormat;
import java.math.BigDecimal;

// A local nearest-neighbour model for intent detection. Amounts and answers
// always use the exact ledger and the same plan as the Savings screen.
final class Coach {
 static final int BUY=0,PACE=1,SAVE=2,LEFT=3,WHY=4,UNKNOWN=-1;
 static final String[][] EXAMPLES={
  {"can i spend amount","is spending amount ok for my budget","can i afford amount","is amount too much","should i buy this for amount","can i pay amount","does amount fit my budget","is amount okay","what if i spent amount on food","can i spend amount and still meet my goal","purchase amount","amount"},
  {"what is my daily budget","how much per day","what can i spend today","how much can i spend each day","daily limit","daily spending pace"},
  {"how much should i save","how to reach my savings goals","am i on track for my target","how can i achieve my goal","how much more to save this month","when will i reach my goal","savings progress","what should i set aside","can i save amount","target"},
  {"how much can i spend","what is left this month","budget remaining","how much is available","money left","how much is safe to spend","what is my balance for spending","my budget"},
  {"show my math","why is my budget low","what did you subtract","breakdown","how is this calculated","why","explain the numbers"}
 };
 static final class Example{
  final int type;final Set<String> words;
  Example(int type,String text){this.type=type;words=tokens(text);}
 }
 static final ArrayList<Example> examples=new ArrayList<>();
 static final Map<String,Double> weights=new HashMap<>();
 static Set<String> tokens(String text){
  Set<String> result=new HashSet<>();
  for(String word:text.split("[^a-z]+"))
   if(!word.isEmpty()&&!" i is it me my to for the a an this you do what how can and on of in ".contains(" "+word+" "))result.add(word);
  return result;
 }
 static {
  for(int i=0;i<EXAMPLES.length;i++)for(String phrase:EXAMPLES[i]){
   Example e=new Example(i,phrase);examples.add(e);
   for(String w:e.words)weights.put(w,weights.getOrDefault(w,0d)+1);
  }
  for(String w:weights.keySet())weights.put(w,Math.pow(1+Math.log((1d+examples.size())/(1+weights.get(w))),2));
 }
 static int intent(String text){
  Set<String> query=tokens(text);double norm=0;
  for(String w:query)norm+=weights.getOrDefault(w,3d);
  if(norm==0)return UNKNOWN;
  double best=.34;int type=UNKNOWN;
  for(Example e:examples){
   double dot=0,n=0;
   for(String w:e.words){double v=weights.get(w);n+=v;if(query.contains(w))dot+=v;}
   double score=n==0?0:dot/Math.sqrt(norm*n);
   if(score>best){best=score;type=e.type;}
  }
  return type;
 }
 static final Pattern NUMBER=Pattern.compile("[0-9][0-9,]*(?:\\.[0-9]+)?(?:\\s*[kK]\\b)?");
 static String rupees(long value){
  return (value<0?"−":"")+"₹"+NumberFormat.getNumberInstance(new Locale("en","IN")).format(BigDecimal.valueOf(Math.abs(value),2));
 }
 static String explain(Plan.Snapshot s){
  return "Monthly limit "+rupees(s.budget)+" − expenses "+rupees(s.spent)+" − saved this month "+rupees(s.added)+" = "+rupees(s.budget-s.spent-s.added)+
   ".\n\nAccount balances "+rupees(s.cash+s.saved+s.owed)+" − all savings "+rupees(s.saved)+" − debts you owe "+rupees(s.owed)+" = "+rupees(s.cash)+
   ".\n\nFrom the lower amount, reserve "+rupees(s.bills)+" for unpaid bills and "+rupees(s.due)+" more for goals. That leaves "+rupees(s.free)+".";
 }
 static String check(Plan.Snapshot s,long price){
  if(s.budget<=0)return "Set your monthly budget first in Savings.";
  if(price<=0)return "Enter a positive purchase price.";
  long left=s.after(price);
  if(s.free<0)return "Your plan is already short by "+rupees(-s.free)+". Spending "+rupees(price)+" would increase that gap to "+rupees(-left)+". Review the budget and goal dates first.";
  if(left<0)return rupees(price)+" is "+rupees(-left)+" over your plan. "+(s.free==0?"There’s no flexible money left.":"Keep it to "+rupees(s.free)+" or less to protect this month’s targets.");
  return rupees(price)+" fits the recorded plan. You’d have "+rupees(left)+" left this month, about "+rupees(left/s.days)+" per day including today."+(left==0?" That uses the whole buffer.":"");
 }
 static String goals(Ledger l,Plan.Snapshot s){
  if(l.plan.goals.isEmpty())return "Create a savings goal with an amount and a deadline. I’ll work out this month’s share.";
  StringBuilder lines=new StringBuilder();
  for(Plan.Goal g:l.plan.goals){
   long need=g.needed(s.month);
   lines.append("\n\n").append(g.name).append(" · ");
   if(g.saved==g.target)lines.append("Target reached.");
   else if(need==0)lines.append("On pace this month. ").append(rupees(g.target-g.saved)).append(" left to reach the goal.");
   else if(g.deadline.isBefore(s.today))lines.append("Past due. ").append(rupees(g.remaining())).append(" left. Update the date in Goals.");
   else lines.append("Set aside ").append(rupees(need)).append(" by ").append(g.due.equals(s.month)?g.deadline.format(Plan.DAY):"month end").append(", about ").append(rupees(g.dailyNeed(s.today))).append(" a day.");
  }
  return (s.free<0?"Your plan is short by "+rupees(-s.free)+". Consider a later target month or reducing planned spending.":s.due==0?"You’ve covered this month’s goal contributions.":"Set aside "+rupees(s.due)+" more this month to stay on pace.")+lines;
 }
 static final class Chat {
  final ArrayDeque<String[]> turns=new ArrayDeque<>();
  long proposal;
  boolean savingsTopic;
  void clear(){turns.clear();proposal=0;savingsTopic=false;}
  void resetTopic(){proposal=0;savingsTopic=false;}
  String send(Ledger l,LocalDate today,String message){
   String text=message.trim();
   if(text.length()==0||text.length()>250)return "Send a question in 250 characters or less.";
   String answer=reply(l,today,text);
   if(turns.size()>=30)turns.removeFirst();
   turns.addLast(new String[]{text,answer});return answer;
  }
  String welcome(Ledger l,LocalDate today){
   if(l.names.isEmpty())return "Hi! I can help plan a purchase or find room for a goal. Start by adding an account with its current balance.";
   if(l.plan.budget==0)return "Hi! I can review spending and debts now. Set a monthly budget to check whether a purchase fits.";
   Plan.Snapshot s=new Plan.Snapshot(l,today);
   return (s.free<0?"Your plan is short by "+rupees(-s.free)+". Want help finding the gap?":"You have "+rupees(s.free)+" available this month after reserves. Thinking of buying something?")+
    "\n\nTry “Can I spend ₹800?” and then “What about half?”";
  }
  String suggest(Ledger l,Plan.Snapshot s){
   if(s.budget==0||l.names.isEmpty())return welcome(l,s.month.atDay(1));
   if(s.free<0){
    String reason=s.cash<s.budget-s.spent-s.added?"Your recorded cash after savings and debts is the tighter limit.":"Your monthly limit after spending and savings is the tighter limit.";
    String step=s.room<0?"Check whether the unpaid bills reserve still includes bills you’ve already paid. Review your latest expenses before adding a purchase.":
      "You can cover "+rupees(s.room)+" of the "+rupees(s.due)+" still needed for goals. Consider moving a flexible deadline in Savings.";
    return "There’s a "+rupees(-s.free)+" gap. "+reason+"\n\n"+step;
   }
   Plan.Goal first=null;
   for(Plan.Goal g:l.plan.goals)if(g.needed(s.month)>0&&(first==null||g.deadline.isBefore(first.deadline)))first=g;
   if(first!=null)return "I’d start with "+first.name+". Target date "+first.deadline.format(Plan.DAY)+". Set aside "+rupees(first.needed(s.month))+" in Goals to cover this month’s share.\n\nI’ve already reserved that amount in the plan. Your remaining daily pace is "+rupees(s.daily())+".";
   if(s.free==0)return "Your current plan uses the entire budget or available balance. Check the breakdown before adding another expense.";
   return "You can average "+rupees(s.daily())+" a day including today. "+(l.plan.goals.isEmpty()?"Give one purchase you’re saving for a target date in Savings. I’ll calculate its monthly share.":"This month’s goal contributions are covered. If a purchase can wait, check what putting that amount toward a goal would do.");
  }
  String spending(Ledger l,Plan.Snapshot s){
   Ledger.Entry largest=null;
   for(Ledger.Entry e:l.entries)if(e.type==Ledger.OUT&&YearMonth.from(Instant.ofEpochMilli(e.date).atZone(ZoneId.systemDefault())).equals(s.month)
     &&(largest==null||e.value>largest.value))largest=e;
   if(largest==null)return "There are no expenses recorded for "+s.month.format(Plan.MONTH)+". Log expenses in Overview and I can show where your money went.";
   return "You’ve recorded "+rupees(s.spent)+" in expenses this month. The largest entry was “"+largest.note+"” at "+rupees(largest.value)+".\n\nIf that cost repeats, include the next unpaid amount in your bill reserve. Reduce the reserve once it’s paid.";
  }
  String reply(Ledger l,LocalDate today,String text){
   Plan.Snapshot s=new Plan.Snapshot(l,today);
   String q=text.toLowerCase(Locale.ENGLISH).replace('’','\'').trim();
   boolean numeric=NUMBER.matcher(q).find();
   if(q.matches(".*\\b(saved|progress|remaining|reached|left|how close)\\b.*")){
    Plan.Goal match=null;
    for(Plan.Goal g:l.plan.goals)if(q.contains(g.name.toLowerCase(Locale.ENGLISH))&&(match==null||g.name.length()>match.name.length()))match=g;
    if(match!=null){
     resetTopic();
     return match.name+" · "+rupees(match.saved)+" saved out of "+rupees(match.target)+" ("+match.percent()+"%). "+
       (match.remaining()==0?"Target reached!":rupees(match.remaining())+" left. Target date "+match.deadline.format(Plan.DAY)+".");
    }
   }
   if(!numeric){
    if(q.matches("(hi|hello|hey|help|how are you|what can you do)[ !?.]*"))return welcome(l,today);
    if(q.matches(".*\\b(debt|debts|owe|owes|owed|lent|borrowed)\\b.*")){
     resetTopic();
     StringBuilder details=new StringBuilder();int n=0;
     for(Ledger.Debt d:l.debts)if(d.remaining()>0&&n++<5)
      details.append("\n").append(d.person).append(d.owedToMe?" owes you ":" · you owe ").append(rupees(d.remaining()));
     return "You owe "+rupees(s.owed)+". Others owe you "+rupees(l.outstanding(true))+"."+details+
        (n>5?"\nSee People for all open debts.":"")+"\n\nI reserve what you owe and don’t count repayments due to you as available cash.";
    }
    if(q.matches(".*\\b(biggest|largest|cut back|where did|where is my money|spending review|expenses|spent this month)\\b.*")){
     resetTopic();return spending(l,s);
    }
    if(q.matches(".*\\b(suggest|suggestions|advice|tip|tips|next step|what should i do|what do you recommend|help me save|recommendations)\\b.*")){
     if(proposal>0){
      long after=s.after(proposal);
      return after<0?"I’d wait on the "+rupees(proposal)+" purchase. "+(s.free<0?suggest(l,s):"It leaves a gap of "+rupees(-after)+". A cheaper option would need to cost "+rupees(s.free)+" or less."):
        "The "+rupees(proposal)+" purchase fits. "+(proposal>s.daily()?"It’s more than one day’s pace. ":"")+"If you buy it, you’ll have "+rupees(after/s.days)+" per day left. If you wait, you keep "+rupees(s.daily())+" per day.";
     }
     return suggest(l,s);
    }
   }
   if(s.budget==0||l.names.isEmpty())return welcome(l,today);
   if(proposal>0&&!numeric){
    if(q.matches(".*\\b(half|halve)\\b.*")){
     proposal=(proposal+1)/2;
     return "At half the price, "+check(s,proposal);
    }
    if(q.matches(".*\\b(skip|wait|don't buy|cancel it|don't spend)\\b.*")){
     String result="Skipping it keeps "+rupees(proposal)+" in your plan. "+(s.free<0?"The original gap is still "+rupees(-s.free)+".":"You’d still have "+rupees(s.free)+" left this month.");
     resetTopic();return result;
    }
    if(q.matches(".*\\b(why|explain|math|breakdown|how come)\\b.*")){
     long left=s.after(proposal);
     return explain(s)+"\n\nSubtract the proposed "+rupees(proposal)+" and "+(left<0?"you’re short by "+rupees(-left):"you have "+rupees(left)+" left")+". No transaction was added.";
    }
    if(q.matches(".*\\b(after that|afterwards|after buying|then|left over|daily|per day|will i have left)\\b.*"))
     return "For the "+rupees(proposal)+" purchase, "+check(s,proposal);
   }
   if(numeric){
    boolean follow=q.matches("^(what about|how about|instead|and|or|try|make it|what if|at)\\s+.*")||q.matches("^(₹|rs\\.?|inr)?\\s*[0-9,.]+\\s*k?\\s*(instead)?[?.!]*$");
    if(follow&&!q.matches(".*\\b(buy|spend|pay|save|deposit|saving|afford)\\b.*"))
     q=(savingsTopic?"can i save ":"can i spend ")+q;
    resetTopic();
   }else if(intent(q)!=WHY)resetTopic();
   return answer(l,today,q,this);
  }
 }
 static String answer(Ledger l,LocalDate today,String input){
  return answer(l,today,input,null);
 }
 static String answer(Ledger l,LocalDate today,String input,Chat session){
  Plan.Snapshot s=new Plan.Snapshot(l,today);
  if(s.budget<=0)return "Set a monthly budget in Savings first. Include both spending and money you intend to save.";
  String q=input.trim().toLowerCase(Locale.ENGLISH);
  String bad="Enter one positive amount in rupees, for example “Can I spend ₹1,250?”";
  String help="Try “Can I spend ₹800?”, “What’s left?”, “Daily limit” or “Am I on track for my goal?”";
  if(q.length()>250||q.isEmpty())return help;
  Matcher m=NUMBER.matcher(q);long price=0;
  if(m.find()){
   String raw=m.group().replaceAll(",$","").replace(" ","");
   if(q.matches(".*(?:\\b(?:per|each|every|daily|weekly|monthly|yearly|annually|recurring|subscription|emi|twice|times)\\b|\\ba (?:day|week|month|year)\\b|/(?:day|week|month|year)).*"))
    return "I can check a one-time cost. Enter the total you’d spend for the rest of this month, or include unpaid recurring bills in your budget reserve.";
   if(q.matches(".*(?:[-−+%/]|\\.[0-9]+\\.[0-9]+|\\b(?:lakh|lakhs|lac|crore|million|thousand|hundred|usd|dollars|eur|gbp|dollar|euro|pounds)\\b|[$€£]).*")||
     q.substring(0,m.start()).endsWith(".")||!raw.matches("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})*,[0-9]{3})(?:\\.[0-9]{1,2})?k?"))return bad;
   String rest=q.substring(m.end());
   if(rest.matches("^[a-z].*")||m.find())return bad;
   try{price=Ledger.parse(raw.replace(",","").replace("k",""))*(raw.endsWith("k")?1000:1);}
   catch(IllegalArgumentException e){return bad;}
   if(price<=0)return bad;
   q=NUMBER.matcher(q).replaceFirst(" amount ");
  }
  int type=intent(q);
  if(price>0){
   if(q.matches(".*\\b(?:save|saving|deposit)\\b.*")&&!q.matches(".*\\b(?:spend|buy|pay|afford)\\b.*")){
    if(session!=null)session.savingsTopic=true;
    long remaining=0;
    for(Plan.Goal g:l.plan.goals)remaining+=g.target-g.saved;
    long available=Math.max(0,Math.min(remaining,s.room));
    if(remaining==0)return "Your plan has "+rupees(Math.max(0,s.room))+" left before new goals. Create a goal in Savings to set money aside.";
    return "You can set aside up to "+rupees(available)+" across your open goals. "+(price>available?"That’s "+rupees(price-available)+" less than you asked about.":"That covers "+rupees(price)+".")+"\n\n"+goals(l,s);
   }
   if(type==BUY||q.matches(".*\\b(?:spend|afford|purchase|buy|spending|pay|spent)\\b.*")){
    if(session!=null)session.proposal=price;
    return check(s,price);
   }
   return help;
  }
  switch(type){
   case SAVE:return goals(l,s);
   case WHY:return explain(s);
   case PACE:return "About "+rupees(s.daily())+" per day for the "+s.days+" days left including today, after bills and goal contributions."+(s.free<0?" The plan is short by "+rupees(-s.free)+".":"");
   case LEFT:return s.free<0?"You’re short by "+rupees(-s.free)+" this month.":rupees(s.free)+" remains after the reserves in your plan.";
   case BUY:return bad;
   default:return help;
  }
 }
}
