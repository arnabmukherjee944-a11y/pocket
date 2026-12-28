package in.pocket.local;
import java.time.*;
class PlanTest {
 static void run()throws Exception{
  checkDatedGoal();
  LocalDate now=LocalDate.of(2026,12,20);
  Ledger l=new Ledger();Plan p=l.plan;
  assert Coach.answer(l,now,"Can I spend ₹800?").contains("Set a monthly budget");
  p.budget=3000000;p.bills=500000;
  l.open("Cash",4000000);l.open("Bank",0);
  l.add(2,0,-1,800000,"Food");
  l.entries.get(2).date=now.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
  l.add(3,0,1,500000,"Transfer");
  l.debts.add(new Ledger.Debt("Loan","",false,200000,123));
  l.debts.add(new Ledger.Debt("Refund","",true,900000,124));
  Plan.Goal trip=new Plan.Goal("Travel",1200000,YearMonth.of(2027,2));p.goals.add(trip);
  Plan.Snapshot s=new Plan.Snapshot(l,now);
  Coach.Chat bot=new Coach.Chat();
  assert bot.send(l,now,"Suggest my next step").contains("Travel");
  assert bot.send(l,now,"Can I spend 14k on a phone?").contains("over your plan");
  assert bot.send(l,now,"What about half?").contains("fits");
  assert bot.proposal==700000;
  assert bot.send(l,now,"What about 350 instead?").contains("fits");
  assert bot.proposal==35000;
  assert bot.send(l,now,"Why?").contains("No transaction");
  assert bot.send(l,now,"What if I skip it?").contains("Skipping");
  assert bot.proposal==0;
  assert bot.send(l,now,"Who owes me?").contains("Refund");
  assert bot.send(l,now,"Where did I spend?").contains("Food");
  assert bot.send(l,now,"Can I save 500?").contains("set aside");
  assert bot.send(l,now,"What about 1500?").contains("set aside");
  assert bot.send(l,now,"Savings goals").contains("Travel");
  assert bot.send(l,now,"Daily limit").contains("per day");
  assert bot.send(l,now,"Can I spend 400 a day?").contains("one-time");
  assert bot.proposal==0&&bot.turns.size()==13;
  assert l.entries.size()==4&&trip.saved==0;
  for(int i=0;i<32;i++)bot.send(l,now,"hello");
  assert bot.turns.size()==30;
  bot.clear();assert bot.turns.isEmpty()&&bot.proposal==0;
  System.out.println("Chat follow-ups, suggestions and session limits passed");
  assert s.cash==3000000&&s.days==12&&s.due==400000&&s.free==1300000;
  assert s.after(1300000)==0&&s.after(1300001)==-1;
  p.reserve(l,trip,150000,now);
  s=new Plan.Snapshot(l,now);
  assert s.free==1300000&&s.due==250000&&s.added==150000;
  p.reserve(l,trip,350000,now);
  s=new Plan.Snapshot(l,now);
  assert s.free==1200000&&s.due==0&&s.saved==500000&&s.daily()==100000;
  assert l.balance(-1)==3200000;
  Plan.Snapshot jan=new Plan.Snapshot(l,now.plusMonths(1));
  assert jan.spent==0&&jan.added==0&&jan.due==350000&&jan.free==1650000;
  for(String q:new String[]{"Can I spend ₹800?","is spending this amount 800 ok for the budget?","can i afford 2k?","₹1,200.50","can i buy headphones for rs 1500?","can I spend 12000 and still meet my goal?"}){
   String answer=Coach.answer(l,now,q);System.out.println(q+" => "+answer);assert answer.contains("fits"):answer;
  }
  assert Coach.answer(l,now,"is ₹12,000.01 ok?").contains("over your plan");
  for(String q:new String[]{"200 or 300","1.234","1 lakh","-50","2.2.2","₹0","2,3","₹1.50 per day 4 days"}){
   String answer=Coach.answer(l,now,q);assert !answer.contains("fits"):answer;
  }
  assert Coach.answer(l,now,"How much can I spend today?").contains("per day");
  assert Coach.answer(l,now,"Am I on track for my goals?").contains("Travel");
  assert Coach.answer(l,now,"Show my math").contains("Account balances");
  assert Coach.answer(l,now,"How much is left?").contains("remains");
  assert Coach.answer(l,now,"Can I save 500?").contains("set aside");
  assert Coach.answer(l,now,"Can I spend 500 per day?").contains("one-time");
  assert Coach.answer(l,now,"Can I spend ₹500 every week?").contains("one-time");
  assert Coach.answer(l,now,"Can I save 8000?").contains("less than");
  assert Coach.answer(l,now,"What’s left?").contains("remains");
  assert Coach.answer(l,now,"hello").contains("Try");
  Plan.Goal phone=new Plan.Goal("Phone",300000,YearMonth.from(now));p.goals.add(phone);
  assert new Plan.Snapshot(l,now).free==900000;
  try{p.reserve(l,phone,300001,now);throw new AssertionError();}catch(IllegalArgumentException ok){}
  p.reserve(l,phone,300000,now);
  assert new Plan.Snapshot(l,now).free==900000;
  Vault vault=new Vault("plan test only".toCharArray(),null);
  Ledger copy=vault.read(vault.seal(l));vault.clear();
  assert copy.plan.goals.size()==2&&new Plan.Snapshot(copy,now).free==900000;
  p.reserve(l,phone,-100000,now);
  assert phone.needed(YearMonth.from(now))==100000;
  try{p.reserve(l,phone,-200001,now);throw new AssertionError();}catch(IllegalArgumentException ok){}
  p.budget=999999;assert new Plan.Snapshot(l,now).free<0;
  assert Coach.answer(l,now,"can i spend 20").contains("short");
  try{p.reserve(l,trip,1,now);throw new AssertionError();}catch(IllegalArgumentException ok){}
  p.budget=10000000;
  assert new Plan.Snapshot(l,now).free==1700000;
  assert !Coach.answer(l,now,"Can I spend 18000").contains("fits");
 }
 static void checkDatedGoal()throws Exception{
  LocalDate today=LocalDate.of(2027,2,10);
  Ledger l=new Ledger();l.open("Cash",900000);l.plan.budget=800000;
  Plan.Goal date=new Plan.Goal("Date night",200000,today.plusDays(4));l.plan.goals.add(date);
  assert date.percent()==0&&date.dailyNeed(today)==40000;
  l.plan.reserve(l,date,75000,today);
  assert date.percent()==37&&date.remaining()==125000&&date.dailyNeed(today)==25000;
  assert new Coach.Chat().send(l,today,"How much have I saved for date night?").contains("37%");
  Vault v=new Vault("goal test secret".toCharArray(),null);
  Ledger restored=v.read(v.seal(l));v.clear();
  Plan.Goal copy=restored.plan.goals.get(0);
  assert copy.deadline.equals(LocalDate.of(2027,2,14))&&copy.saved==75000;
  restored.plan.reserve(restored,copy,-25000,today);
  assert copy.saved==50000&&copy.percent()==25&&copy.remaining()==150000;
  restored.plan.reserve(restored,copy,150000,today);
  assert copy.dailyNeed(today)==0&&copy.percent()==100&&restored.balance(0)==900000;
  java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
  java.io.DataOutputStream old=new java.io.DataOutputStream(bytes);
  old.writeInt(1);old.writeLong(500000);old.writeLong(7000);old.writeInt(1);
  old.writeUTF("Trip");old.writeLong(150000);old.writeUTF("2028-02");old.writeLong(50000);old.writeLong(10000);old.writeUTF("2027-02");
  Plan migrated=new Plan();migrated.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
  Plan.Goal g=migrated.goals.get(0);
  assert g.deadline.equals(LocalDate.of(2028,2,29))&&g.saved==50000&&g.added(YearMonth.from(today))==10000;
  System.out.println("Dated goals, save, release, completion and legacy migration passed");
 }
}
