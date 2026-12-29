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
 static String review(Plan.Week w,Plan.Snapshot s){
  if(w.reviewed)return "You’ve already saved from this review. You can still add money in Goals or Savings.";
  if(w.skipped)return "You skipped this suggestion. Your money stays available.";
  long suggestion=w.suggestion(s);
  if(suggestion==0)return "No extra savings suggested. Keep the money available for now.";
  return "You could set aside up to "+rupees(suggestion)+". This includes the weekly amount from your existing balance. Choose any amount or skip.";
 }
 static String weekSummary(Ledger l,Plan.Snapshot s,boolean previous){
  Plan.Week w=previous?new Plan.Week(l,s.today.minusWeeks(1)):s.week;
  return w.dates()+"\nFrom existing funds "+rupees(w.fromBalance)+", income "+rupees(w.earned)+", spent "+rupees(w.spent)+", net saved "+rupees(w.saved)+"."+
   (w.legacyReceipt>0?" A previous allowance credit is included in income and counts toward this week’s base.":"")+
   (w.limit==0?"":w.spent>w.limit?" Over the weekly limit by "+rupees(w.spent-w.limit)+".":" Weekly limit left "+rupees(w.limit-w.spent)+".")+
   (previous?"":"\n\n"+cashSummary(s))+"\n\n"+review(w,s)+" Open My week to review it.";
 }
 static String weekMath(Plan.Snapshot s){
  Plan.Week w=s.week;
  String line=rupees(w.fromBalance)+" from balance + "+rupees(w.earned)+" earned − "+rupees(w.spent)+" spent";
  if(s.weeklySpendable()<w.remaining()){
   boolean limited=w.limit>0&&Math.max(0,w.limit-w.spent)==s.weeklySpendable();
   line+=limited?". Capped by your weekly limit.":". Capped by account funds after savings, bills and debts.";
  }else if(w.spent>w.fromBalance+w.earned)line+=". No weekly funds left.";
  return line;
 }
 static String cashSummary(Plan.Snapshot s){
  return rupees(s.weeklySpendable())+" free to spend this week. "+weekMath(s);
 }
 static String explain(Plan.Snapshot s){
  String start=s.settings.limit>0?"Custom spending limit ":"Recorded income ";
  return cashSummary(s)+"\n\nMonthly budget\n"+start+rupees(s.budget)+" − expenses "+rupees(s.spent)+" − unpaid bills "+rupees(s.bills)+" = "+rupees(s.free)+
   ".\n\nYour weekly base uses money already in your accounts. Only recorded expenses reduce your balance.";
 }
 static String check(Plan.Snapshot s,long price){
  if(price<=0)return "Enter a positive purchase price.";
  long left=s.after(price),cash=s.weeklySpendable();
  long weekly=s.week.limit-s.week.spent-price;
  String funds=price>cash?"You have "+rupees(cash)+" free this week. That’s "+rupees(price-cash)+" short.":
    "You have "+rupees(cash)+" free this week. After spending "+rupees(price)+", you’d have "+rupees(cash-price)+" left this week and "+rupees(s.saved)+" still saved.";
  if(s.week.limit>0&&weekly<0)return "That would put you "+rupees(-weekly)+" over your weekly limit. "+funds;
  if(price>cash)return funds+" "+weekMath(s);
  if(s.planned()&&s.free<0)return funds+" Your separate monthly plan is already short by "+rupees(-s.free)+".";
  if(s.planned()&&left<0)return funds+" That’s "+rupees(-left)+" over your plan for the month.";
  return rupees(price)+" fits. "+funds;
 }
 static String goals(Ledger l,Plan.Snapshot s){
  if(l.plan.goals.isEmpty())return piggy(l,s)+" You can also create a dated goal in Goals.";
  StringBuilder lines=new StringBuilder();
  for(Plan.Goal g:l.plan.goals){
   long need=g.needed(s.month);
   lines.append("\n\n").append(g.name).append(" · ");
   if(g.saved==g.target)lines.append("Target reached.");
   else if(need==0)lines.append("On pace this month. ").append(rupees(g.target-g.saved)).append(" left to reach the goal.");
   else if(g.deadline.isBefore(s.today))lines.append("Past due. ").append(rupees(g.remaining())).append(" left. Update the date in Goals.");
   else lines.append("Set aside ").append(rupees(need)).append(" by ").append(g.due.equals(s.month)?g.deadline.format(Plan.DAY):"month end").append(", about ").append(rupees(g.dailyNeed(s.today))).append(" a day.");
  }
  return (s.due==0?"You’ve covered this month’s goal contributions.":"Set aside "+rupees(s.due)+" more this month to stay on pace.")+lines;
 }
 static String piggy(Ledger l,Plan.Snapshot s){
  return "Piggy bank balance "+rupees(l.plan.piggy.saved)+". Net saved this month across the piggy bank and goals "+rupees(s.added)+
   ". Income "+rupees(s.earned)+". Total account balance "+rupees(l.balance(-1))+". "+
   rupees(l.plan.available(l,-1))+" remains after piggy bank and goal savings. After bills and debts, that leaves "+rupees(s.unallocatedAfterBills())+
   ". Use Savings → Add money to set aside money from an account. Your budget stays the same.";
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
   Plan.Snapshot s=new Plan.Snapshot(l,today);
   return cashSummary(s)+"\n\nTry “Can I spend ₹100 on pizza?” or “Weekly review”.";
  }
  String suggest(Ledger l,Plan.Snapshot s){
   if(!s.planned()||l.names.isEmpty())return welcome(l,s.today);
   if(s.free<0){
    String step="Check whether unpaid bills still include bills you’ve paid. Review your latest expenses before adding a purchase.";
    return "There’s a "+rupees(-s.free)+" budget gap.\n\n"+step;
   }
   Plan.Goal first=null;
   for(Plan.Goal g:l.plan.goals)if(g.needed(s.month)>0&&(first==null||g.deadline.isBefore(first.deadline)))first=g;
   if(first!=null)return "I’d start with "+first.name+". Target date "+first.deadline.format(Plan.DAY)+". Set aside "+rupees(first.needed(s.month))+" in Goals to cover this month’s share.\n\nOnly Add money records a contribution. Your daily pace through Sunday is "+rupees(s.throughSunday())+".";
   if(s.free==0)return "Your monthly budget is fully used. Check the breakdown before adding another expense.";
   return "Your weekly funds average "+rupees(s.throughSunday())+" a day through Sunday. "+(l.plan.goals.isEmpty()?"Give one purchase you’re saving for a target date in Goals. I’ll calculate its monthly share.":"This month’s goal contributions are covered. If a purchase can wait, check what putting that amount toward a goal would do.");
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
   if(!numeric&&(q.contains("this week")||q.contains("last week")||q.contains("weekly")||q.contains("allowance"))){
    resetTopic();return weekSummary(l,s,q.contains("last week"));
   }
   if(!numeric&&(q.contains("free to spend")||q.contains("spare cash")||q.contains("how much can i spend")&&!q.contains("today"))){
    resetTopic();return cashSummary(s);
   }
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
      return check(s,proposal);
     }
     return suggest(l,s);
    }
   }
   if(l.names.isEmpty())return welcome(l,today);
   if(proposal>0&&!numeric){
    if(q.matches(".*\\b(half|halve)\\b.*")){
     proposal=(proposal+1)/2;
     return "At half the price, "+check(s,proposal);
    }
    if(q.matches(".*\\b(skip|wait|don't buy|cancel it|don't spend)\\b.*")){
     String result="Skipping it keeps "+rupees(s.weeklySpendable())+" free this week.";
     resetTopic();return result;
    }
    if(q.matches(".*\\b(why|explain|math|breakdown|how come)\\b.*")){
     return (s.planned()?explain(s):cashSummary(s))+"\n\n"+check(s,proposal)+" No transaction was added.";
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
   if((q.contains("piggy")||q.matches(".*\\b(?:save|saving|deposit)\\b.*"))&&!q.matches(".*\\b(?:spend|buy|pay|afford)\\b.*")){
    if(session!=null)session.savingsTopic=true;
    long available=s.unallocatedAfterBills();
    return "Across your accounts, you can set aside "+rupees(available)+" after existing savings, bills and debts. "+
      (price>available?"That’s "+rupees(price-available)+" less than you asked about.":"That covers "+rupees(price)+".")+
      "\n\nUse Savings → Add money. Choose one account at a time. Your budget stays the same.";
   }
   if(type==BUY||q.matches(".*\\b(?:spend|afford|purchase|buy|spending|pay|spent)\\b.*")){
    if(l.names.isEmpty())return "Add an account first.";
    if(session!=null)session.proposal=price;
    return check(s,price);
   }
   return help;
  }
  if(q.contains("free to spend")||q.contains("spare cash"))return cashSummary(s);
  if(q.contains("how much should i save"))return weekSummary(l,s,false);
  if(q.contains("piggy")||q.contains("income")||q.contains("saved this month"))return piggy(l,s);
  if(type==PACE)return "Through Sunday, that’s "+rupees(s.throughSunday())+" per day including today. "+cashSummary(s);
  if(type==LEFT&&!q.contains("budget")&&!q.contains("month"))return cashSummary(s);
  if(type==WHY)return explain(s);
  if(!s.planned()&&type!=SAVE)return "Record income or set a limit to start this month’s budget.";
  switch(type){
   case SAVE:return goals(l,s);
   case LEFT:return s.free<0?"You’re short by "+rupees(-s.free)+" this month.":rupees(s.free)+" remains in your budget after expenses and unpaid bills.";
   case BUY:return bad;
   default:return help;
  }
 }
}
