package in.pocket.local;

import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

final class Plan {
 static final class Budget {
  final long limit,bills; // A zero override follows recorded income.
  Budget(long limit,long bills){
   if(limit<0||bills<0)throw new IllegalArgumentException();
   this.limit=limit;this.bills=bills;
  }
  long spendingLimit(long earned){return limit>0?limit:earned;}
 }
 boolean needsUpgrade;
 final TreeMap<YearMonth,Budget> months=new TreeMap<>();
 final TreeMap<YearMonth,Long> netSaved=new TreeMap<>();
 Budget budgetFor(YearMonth month){
  return months.getOrDefault(month,new Budget(0,0));
 }
 static class Pot {
  long saved;
  // -1 is a legacy allocation or money from an account removed by the user.
  final TreeMap<Integer,Long> funds=new TreeMap<>();
  long held(int account){return funds.getOrDefault(account,0L);}
  void change(int account,long amount){
   long next=Math.addExact(held(account),amount);
   if(next<0||amount==0)throw new IllegalArgumentException();
   saved=Math.addExact(saved,amount);
   if(next==0)funds.remove(account);else funds.put(account,next);
  }
  void removeAccount(int removed){
   TreeMap<Integer,Long> next=new TreeMap<>();
   for(Map.Entry<Integer,Long> part:funds.entrySet()){
    int index=Ledger.remap(part.getKey(),removed);
    next.put(index,Math.addExact(next.getOrDefault(index,0L),part.getValue()));
   }
   funds.clear();funds.putAll(next);
  }
  void writeFunds(DataOutputStream d)throws IOException{
   d.writeInt(funds.size());
   for(Map.Entry<Integer,Long> part:funds.entrySet()){
    d.writeInt(part.getKey());d.writeLong(part.getValue());
   }
  }
  void readFunds(DataInputStream d)throws IOException{
   for(int i=d.readInt();i>0;i--)change(d.readInt(),d.readLong());
  }
 }
 final Pot piggy=new Pot();
 final ArrayList<Goal> goals=new ArrayList<>();
 static final DateTimeFormatter MONTH=DateTimeFormatter.ofPattern("MMM yyyy",Locale.ENGLISH);
 static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("d MMM yyyy",Locale.ENGLISH);
 static final class Goal extends Pot {
  String name;
  long target,monthAdded;
  final LocalDate deadline;
  final YearMonth due;
  YearMonth updated;
  Goal(String name,long target,YearMonth due){
   this(name,target,due.atEndOfMonth());
  }
  Goal(String name,long target,LocalDate deadline){
   this.name=name.trim();this.target=target;this.deadline=deadline;this.due=YearMonth.from(deadline);
   if(this.name.isEmpty()||this.name.length()>40||target<=0)throw new IllegalArgumentException();
  }
  long remaining(){return target-saved;}
  int percent(){return (int)(saved*100/target);}
  long dailyNeed(LocalDate today){
   YearMonth month=YearMonth.from(today);
   LocalDate end=deadline.isBefore(month.atEndOfMonth())?deadline:month.atEndOfMonth();
   long days=Math.max(1,ChronoUnit.DAYS.between(today,end)+1);
   return (needed(month)+days-1)/days;
  }
  long added(YearMonth month){return month.equals(updated)?monthAdded:0;}
  long needed(YearMonth month){
   // Spread the opening shortfall over the months left, including this month.
   long months=Math.max(1,ChronoUnit.MONTHS.between(month,due)+1);
   long contribution=added(month);
   return Math.max(0,(target-saved+contribution+months-1)/months-contribution);
  }
 }
 static final class DiaryEntry {
  final LocalDate date;
  final String title,body;
  // An optional annotation in paise. It never participates in ledger calculations.
  final Long amount;
  DiaryEntry(LocalDate date,String title,String body){this(date,title,body,null);}
  DiaryEntry(LocalDate date,String title,String body,Long amount){
   this.date=date;this.title=title.trim();this.body=body.trim();this.amount=amount;
   if(amount!=null&&amount<0)throw new IllegalArgumentException();
   if(date==null||this.title.length()>80||this.body.length()>5000||
      (this.title.isEmpty()&&this.body.isEmpty()))throw new IllegalArgumentException();
  }
 }
 final ArrayList<DiaryEntry> diary=new ArrayList<>();
 long goalTotal(){
  long sum=0;
  for(Goal g:goals)sum=Math.addExact(sum,g.saved);
  return sum;
 }
 long reserved(int account){
  long total=account<0?piggy.saved:piggy.held(account);
  for(Goal g:goals)total=Math.addExact(total,account<0?g.saved:g.held(account));
  return total;
 }
 long available(Ledger l,int account){
  long combined=l.balance(-1)-reserved(-1);
  return Math.max(0,account<0?combined:Math.min(combined,l.balance(account)-reserved(account)));
 }
 long canAdd(Ledger l,Pot pot,int account){
  long available=available(l,account);
  return pot instanceof Goal?Math.min(available,((Goal)pot).remaining()):available;
 }
 void removeAccount(int removed){
  piggy.removeAccount(removed);
  for(Goal g:goals)g.removeAccount(removed);
 }
 static LocalDate monday(LocalDate date){return date.with(DayOfWeek.MONDAY);}
 // Each change applies from that Monday onward. No money is posted to the ledger.
 final TreeMap<LocalDate,Long> allowances=new TreeMap<>();
 Plan(){allowances.put(monday(LocalDate.now()),20000L);}
 long allowanceFor(LocalDate day){
  Map.Entry<LocalDate,Long> setting=allowances.floorEntry(monday(day));
  return setting==null?0:setting.getValue();
 }
 LocalDate weeklyStart;
 final TreeMap<LocalDate,Long> limits=new TreeMap<>();
 final TreeMap<LocalDate,Long> weeklySaved=new TreeMap<>();
 final TreeSet<LocalDate> skipped=new TreeSet<>();
 final TreeSet<LocalDate> reviewed=new TreeSet<>();
 static final class Week {
  final LocalDate start;
  final long fromBalance,earned,spent,saved,limit,legacyReceipt;
  final boolean skipped,reviewed;
  Week(Ledger l,LocalDate date){
   start=monday(date);
   ZoneId zone=ZoneId.systemDefault();
   long first=start.atStartOfDay(zone).toInstant().toEpochMilli();
   long end=start.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli();
   long home=0,work=0,out=0;
   for(Ledger.Entry e:l.entries){
    if(e.date<first||e.date>=end)continue;
    if(e.type==Ledger.HOME)home=Math.addExact(home,e.value);
    if(e.type==Ledger.IN)work=Math.addExact(work,e.value);
    if(e.type==Ledger.OUT)out=Math.addExact(out,e.value);
   }
   // Older versions posted actual credits. Count those once and preserve the ledger.
   legacyReceipt=home;
   fromBalance=Math.max(0,l.plan.allowanceFor(start)-home);
   earned=Math.addExact(work,home);spent=out;
   saved=l.plan.weeklySaved.getOrDefault(start,0L);
   limit=l.plan.limits.getOrDefault(start,0L);
   skipped=l.plan.skipped.contains(start);reviewed=l.plan.reviewed.contains(start);
  }
  String dates(){return start.format(DAY)+" – "+start.plusDays(6).format(DAY);}
  // Savings already reduce unallocated account funds. Never charge them to the weekly plan.
  long remaining(){return Math.max(0,fromBalance+earned-spent);}
  long suggestion(Snapshot current){
   if(reviewed||skipped)return 0;
   // Avoid suggesting savings already made during the review period.
   return Math.min(current.unallocatedAfterBills(),Math.max(0,remaining()-Math.max(0,saved)));
  }
 }
 static void writeWeeks(DataOutputStream d,TreeMap<LocalDate,Long> values)throws IOException{
  d.writeInt(values.size());
  for(Map.Entry<LocalDate,Long> e:values.entrySet()){
   d.writeLong(e.getKey().toEpochDay());d.writeLong(e.getValue());
  }
 }
 static void readWeeks(DataInputStream d,TreeMap<LocalDate,Long> values)throws IOException{
  for(int i=d.readInt();i>0;i--)values.put(LocalDate.ofEpochDay(d.readLong()),d.readLong());
 }
 static final class Snapshot {
  final Week week;
  final LocalDate today;
  final YearMonth month;
  final int days;
  final Budget settings;
  final long earned,budget,bills,spent,saved,added,due,owed,cash,free;
  Snapshot(Ledger ledger,LocalDate date){
   Plan p=ledger.plan;today=date;week=new Week(ledger,date);
   month=YearMonth.from(date);days=date.lengthOfMonth()-date.getDayOfMonth()+1;
   settings=p.budgetFor(month);bills=settings.bills;owed=ledger.outstanding(false);
   long expenses=0,income=0,required=0;
   ZoneId zone=ZoneId.systemDefault();
   long begin=month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
   long end=month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
   for(Ledger.Entry e:ledger.entries){
    if(e.date<begin||e.date>=end)continue;
    if(e.type==Ledger.OUT)expenses=Math.addExact(expenses,e.value);
    if(e.type==Ledger.IN||e.type==Ledger.HOME)income=Math.addExact(income,e.value);
   }
   for(Goal g:p.goals)required=Math.addExact(required,g.needed(month));
   earned=income;
   budget=settings.spendingLimit(earned);
   spent=expenses;saved=p.reserved(-1);added=p.netSaved.getOrDefault(month,0L);due=required;
   cash=ledger.balance(-1)-saved-owed;
   // Earmarking existing cash never changes the spending budget or daily pace.
   free=budget-spent-bills;
  }
  long unallocatedAfterBills(){return Math.max(0,cash-bills);}
  long weeklySpendable(){
   // Only the designated portion of existing funds enters the weekly calculation.
   long amount=Math.min(week.remaining(),unallocatedAfterBills());
   return week.limit>0?Math.min(amount,Math.max(0,week.limit-week.spent)):amount;
  }
  long outsideWeek(){return unallocatedAfterBills()-weeklySpendable();}
  long throughSunday(){return weeklySpendable()/(8-today.getDayOfWeek().getValue());}
  boolean planned(){return settings.limit>0||earned>0;}
  long after(long value){return free-value;}
  long daily(){return Math.max(0,free)/days;}
 }
 void reserve(Ledger l,Pot pot,int account,long value,LocalDate date){
  if(l.plan!=this||(pot!=piggy&&!goals.contains(pot))||account< -1||account>=l.names.size()
    ||value==0||value>0&&(account<0||value>canAdd(l,pot,account)))throw new IllegalArgumentException();
  YearMonth month=YearMonth.from(date);
  long net=Math.addExact(netSaved.getOrDefault(month,0L),value);
  LocalDate start=monday(date);
  long weekly=Math.addExact(weeklySaved.getOrDefault(start,0L),value);
  pot.change(account,value);
  if(weekly==0)weeklySaved.remove(start);else weeklySaved.put(start,weekly);
  if(pot instanceof Goal){
   Goal g=(Goal)pot;
   g.monthAdded=Math.max(0,g.added(month)+value);g.updated=month;
  }
  if(net==0)netSaved.remove(month);else netSaved.put(month,net);
 }
 void write(DataOutputStream d)throws IOException{
  d.writeInt(8);writeWeeks(d,allowances);d.writeUTF(weeklyStart==null?"":weeklyStart.toString());
  writeWeeks(d,limits);writeWeeks(d,weeklySaved);
  d.writeInt(skipped.size());for(LocalDate day:skipped)d.writeLong(day.toEpochDay());
  d.writeInt(reviewed.size());for(LocalDate day:reviewed)d.writeLong(day.toEpochDay());
  d.writeInt(months.size());
  for(Map.Entry<YearMonth,Budget> entry:months.entrySet()){
   Budget b=entry.getValue();
   d.writeUTF(entry.getKey().toString());d.writeLong(b.limit);d.writeLong(b.bills);
  }
  d.writeInt(netSaved.size());
  for(Map.Entry<YearMonth,Long> entry:netSaved.entrySet()){
   d.writeUTF(entry.getKey().toString());d.writeLong(entry.getValue());
  }
  piggy.writeFunds(d);
  d.writeInt(goals.size());
  for(Goal g:goals){
   d.writeUTF(g.name);d.writeLong(g.target);d.writeUTF(g.deadline.toString());g.writeFunds(d);
   d.writeLong(g.monthAdded);d.writeUTF(g.updated==null?"":g.updated.toString());
  }
  d.writeInt(diary.size());
  for(DiaryEntry e:diary){
   d.writeLong(e.date.toEpochDay());d.writeUTF(e.title);d.writeUTF(e.body);
   d.writeBoolean(e.amount!=null);if(e.amount!=null)d.writeLong(e.amount);
  }
 }
 void read(DataInputStream d)throws IOException{
  int version=d.readInt();if(version<1||version>8)throw new IOException("Unknown plan format");
  if(version>=4){
   allowances.clear();
   if(version==4)allowances.put(monday(LocalDate.now()),d.readLong());
   else readWeeks(d,allowances);
   String since=d.readUTF();
   if(!since.isEmpty())weeklyStart=LocalDate.parse(since);
   readWeeks(d,limits);readWeeks(d,weeklySaved);
   for(int i=d.readInt();i>0;i--)skipped.add(LocalDate.ofEpochDay(d.readLong()));
   for(int i=d.readInt();i>0;i--)reviewed.add(LocalDate.ofEpochDay(d.readLong()));
  }
  if(version<4)weeklyStart=LocalDate.now();
  needsUpgrade=version<8;
  if(version<3){
   long limit=d.readLong(),bills=d.readLong();
   if(limit>0||bills>0)months.put(YearMonth.now(),new Budget(limit,bills));
  }else{
   for(int i=d.readInt();i>0;i--){
    months.put(YearMonth.parse(d.readUTF()),new Budget(d.readLong(),d.readLong()));
    if(version==3)d.readInt(); // Retired percentage reminder.
   }
   for(int i=d.readInt();i>0;i--)netSaved.put(YearMonth.parse(d.readUTF()),d.readLong());
   piggy.readFunds(d);
  }
  for(int i=d.readInt();i>0;i--){
   String name=d.readUTF();long target=d.readLong();String date=d.readUTF();
   Goal g=new Goal(name,target,version==1?YearMonth.parse(date).atEndOfMonth():LocalDate.parse(date));
   if(version<3){
    long saved=d.readLong();if(saved>0)g.change(-1,saved);
   }else g.readFunds(d);
   g.monthAdded=d.readLong();String m=d.readUTF();
   if(!m.isEmpty()){
    g.updated=YearMonth.parse(m);
    if(version<3)netSaved.put(g.updated,Math.addExact(netSaved.getOrDefault(g.updated,0L),g.monthAdded));
   }
   goals.add(g);
  }
  if(version>=6)for(int i=d.readInt();i>0;i--){
   LocalDate date=LocalDate.ofEpochDay(d.readLong());
   String title=d.readUTF(),body=d.readUTF();
   Long amount=null;
   if(version==6){
    d.readInt(); // Ignore the old account link, preserving only the displayed amount.
    long previous=d.readLong();if(previous>0)amount=previous;
   }else if(version>=8&&d.readBoolean())amount=d.readLong();
   diary.add(new DiaryEntry(date,title,body,amount));
  }
 }
}
