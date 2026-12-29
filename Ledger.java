package in.pocket.local;
import java.util.*;
import java.math.*;
import java.io.*;
final class Ledger {
 final Plan plan=new Plan();
 final ArrayList<String> names=new ArrayList<>();
 final ArrayList<Entry> entries=new ArrayList<>();
 final ArrayList<Debt> debts=new ArrayList<>();
 static final class Debt{
  final String person,note;
  final boolean owedToMe;
  final long amount,created;
  long paid;
  Debt(String name,String note,boolean direction,long amount,long created){
   this.person=name.trim();this.note=note.trim();this.owedToMe=direction;this.amount=amount;this.created=created;
   if(person.isEmpty()||person.length()>48||this.note.length()>100||amount<=0)throw new IllegalArgumentException();
  }
  long remaining(){return amount-paid;}
  void pay(long value){
   if(value<=0||value>remaining())throw new IllegalArgumentException();
   paid+=value;
  }
 }
 long outstanding(boolean owedToMe){
  long sum=0;
  for(Debt debt:debts)if(debt.owedToMe==owedToMe)sum=Math.addExact(sum,debt.remaining());
  return sum;
 }
 // HOME is only read from previously saved allowance receipts.
 static final int OPEN=0,IN=1,OUT=2,MOVE=3,TRANSFER_IN=4,TRANSFER_OUT=5,HOME=6;
 static long parse(String s){
  if(!s.matches("[0-9]{1,11}([.][0-9]{1,2})?")) throw new IllegalArgumentException();
  return new BigDecimal(s).movePointRight(2).longValueExact();
 }
 static class Entry{
  int type,a,b;long value,date;String note;
  Entry(int type,int a,int b,long value,long date,String note){
   this.type=type;this.a=a;this.b=b;this.value=value;this.date=date;this.note=note;
  }
  long delta(int id){
   if(type==MOVE)return id==a?-value:id==b?value:0;
   return id<0||id==a?(type==OUT||type==TRANSFER_OUT?-value:value):0;
  }
 }
 long balance(int id){
  long sum=0;for(Entry e:entries)sum=Math.addExact(sum,e.delta(id));return sum;
 }
 static int remap(int current,int removed){
  return current==removed?-1:current>removed?current-1:current;
 }
 // Prepare a separate candidate so cancel and failed writes leave this ledger untouched.
 Ledger withoutAccount(int removed)throws IOException{
  if(removed<0||removed>=names.size())throw new IllegalArgumentException("Choose an account");
  Ledger next=decode(encode());
  next.names.remove(removed);
  next.plan.removeAccount(removed);
  ListIterator<Entry> it=next.entries.listIterator();
  while(it.hasNext()){
   Entry e=it.next();
   if(e.type==MOVE&&(e.a==removed||e.b==removed)){
    // Keep just the other side. Neither direction is new income or spending.
    boolean incoming=e.a==removed;
    int other=incoming?e.b:e.a;
    it.set(new Entry(incoming?TRANSFER_IN:TRANSFER_OUT,remap(other,removed),-1,e.value,e.date,
      incoming?"Transfer from deleted account":"Transfer to deleted account"));
   }else if(e.a==removed){
    it.remove();
   }else{
    e.a=remap(e.a,removed);
    e.b=e.type==MOVE?remap(e.b,removed):-1;
   }
  }
  if(next.balance(-1)!=Math.subtractExact(balance(-1),balance(removed)))throw new IOException("Balance mismatch");
  return next;
 }
 void open(String name,long value){
  name=name.trim();
  if(name.isEmpty()||name.length()>32||value<0)throw new IllegalArgumentException();
  for(String n:names)if(n.equalsIgnoreCase(name))throw new IllegalArgumentException();
  names.add(name);entries.add(new Entry(OPEN,names.size()-1,-2,value,System.currentTimeMillis(),"Opening balance"));
 }
 void add(int type,int a,int b,long value,String note){
  if(a<0||a>=names.size()||value<=0||type<1||type>3||note.length()>100)throw new IllegalArgumentException();
  if(type==MOVE&&(a==b||b<0||b>=names.size()))throw new IllegalArgumentException();
  entries.add(new Entry(type,a,b,value,System.currentTimeMillis(),note));
  try{balance(-1);balance(a);if(type==MOVE)balance(b);}catch(ArithmeticException ex){entries.remove(entries.size()-1);throw ex;}
 }
 byte[] encode()throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(out);
  d.writeInt(names.size());for(String n:names)d.writeUTF(n);
  d.writeInt(entries.size());for(Entry e:entries){d.writeInt(e.type);d.writeInt(e.a);d.writeInt(e.b);d.writeLong(e.value);d.writeLong(e.date);d.writeUTF(e.note);}
  d.writeInt(debts.size());
  for(Debt debt:debts){
   d.writeUTF(debt.person);d.writeUTF(debt.note);d.writeBoolean(debt.owedToMe);
   d.writeLong(debt.amount);d.writeLong(debt.created);d.writeLong(debt.paid);
  }
  plan.write(d);
  return out.toByteArray();
 }
 static Ledger decode(byte[] bytes)throws IOException{
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(bytes));Ledger l=new Ledger();
  for(int i=d.readInt();i>0;i--)l.names.add(d.readUTF());
  for(int i=d.readInt();i>0;i--)l.entries.add(new Entry(d.readInt(),d.readInt(),d.readInt(),d.readLong(),d.readLong(),d.readUTF()));
  // Earlier Pocket files end immediately after the transactions.
  if(d.available()>0)for(int i=d.readInt();i>0;i--){
   Debt debt=new Debt(d.readUTF(),d.readUTF(),d.readBoolean(),d.readLong(),d.readLong());
   long paid=d.readLong();if(paid!=0)debt.pay(paid);l.debts.add(debt);
  }
  if(d.available()>0)l.plan.read(d);
  return l;
 }
}
