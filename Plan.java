package in.pocket.local;

import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

final class Plan {
 long budget, bills;
 final ArrayList<Goal> goals=new ArrayList<>();
 static final DateTimeFormatter MONTH=DateTimeFormatter.ofPattern("MMM yyyy",Locale.ENGLISH);
 static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("d MMM yyyy",Locale.ENGLISH);
 static final class Goal {
  String name;
  long target,saved,monthAdded;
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
  void change(long amount,YearMonth month){
   if(amount==0||amount>target-saved||amount< -saved)throw new IllegalArgumentException();
   monthAdded=Math.max(0,added(month)+amount);
   updated=month;saved+=amount;
  }
 }
 static final class Snapshot {
  final LocalDate today;
  final YearMonth month;
  final int days;
  final long budget,bills,spent,saved,added,due,owed,cash,room,free;
  Snapshot(Ledger ledger,LocalDate date){
   Plan p=ledger.plan;today=date;
   month=YearMonth.from(date);days=date.lengthOfMonth()-date.getDayOfMonth()+1;
   budget=p.budget;bills=p.bills;owed=ledger.outstanding(false);
   long expenses=0,all=0,current=0,required=0;
   ZoneId zone=ZoneId.systemDefault();
   long begin=month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
   long end=month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
   for(Ledger.Entry e:ledger.entries)
    if(e.type==Ledger.OUT&&e.date>=begin&&e.date<end)expenses=Math.addExact(expenses,e.value);
   for(Goal g:p.goals){
    all=Math.addExact(all,g.saved);current=Math.addExact(current,g.added(month));
    required=Math.addExact(required,g.needed(month));
   }
   spent=expenses;saved=all;added=current;due=required;
   cash=ledger.balance(-1)-saved-owed;
   room=Math.min(budget-spent-added,cash)-bills;
   free=room-due;
  }
  long canSave(Goal g){
   return Math.max(0,Math.min(g.target-g.saved,Math.min(room,g.needed(month)+Math.max(0,free))));
  }
  long after(long value){return free-value;}
  long daily(){return Math.max(0,free)/days;}
 }
 void reserve(Ledger l,Goal g,long value,LocalDate date){
  Snapshot s=new Snapshot(l,date);
  if(!goals.contains(g)||value>0&&(budget<=0||value>s.canSave(g)))throw new IllegalArgumentException();
  g.change(value,s.month);
 }
 void write(DataOutputStream d)throws IOException{
  d.writeInt(2);d.writeLong(budget);d.writeLong(bills);d.writeInt(goals.size());
  for(Goal g:goals){
   d.writeUTF(g.name);d.writeLong(g.target);d.writeUTF(g.deadline.toString());d.writeLong(g.saved);
   d.writeLong(g.monthAdded);d.writeUTF(g.updated==null?"":g.updated.toString());
  }
 }
 void read(DataInputStream d)throws IOException{
  int version=d.readInt();if(version!=1&&version!=2)throw new IOException("Unknown plan format");
  budget=d.readLong();bills=d.readLong();
  for(int i=d.readInt();i>0;i--){
   String name=d.readUTF();long target=d.readLong();String date=d.readUTF();
   Goal g=new Goal(name,target,version==1?YearMonth.parse(date).atEndOfMonth():LocalDate.parse(date));
   g.saved=d.readLong();g.monthAdded=d.readLong();String m=d.readUTF();
   if(!m.isEmpty())g.updated=YearMonth.parse(m);goals.add(g);
  }
 }
}
