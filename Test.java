package in.pocket.local;
import java.util.*;
class Test{
 static void deletionTests()throws Exception{
  Ledger l=new Ledger();
  l.open("Left",10000);l.open("Middle",15000);l.open("Right",20000);
  l.add(Ledger.OUT,1,-1,300,"removed expense");
  l.add(Ledger.IN,1,-1,150,"removed income");
  l.add(Ledger.MOVE,1,2,2600,"private note");
  l.add(Ledger.MOVE,0,1,1000,"private note");
  l.add(Ledger.MOVE,2,0,300,"kept transfer");
  l.add(Ledger.OUT,2,-1,500,"kept expense");
  l.add(Ledger.IN,0,-1,75,"kept income");
  l.plan.months.put(java.time.YearMonth.now(),new Plan.Budget(50000,100));
  l.debts.add(new Ledger.Debt("Friend","Lunch",false,100,0));
  java.time.LocalDate today=java.time.LocalDate.now();
  Plan.Goal goal=new Plan.Goal("Trip",2500,today.plusDays(5));l.plan.goals.add(goal);
  l.plan.reserve(l,goal,2,500,today);
  byte[] original=l.encode();
  for(int invalid:new int[]{-1,3}){
   try{l.withoutAccount(invalid);throw new AssertionError();}catch(IllegalArgumentException ok){}
  }
  for(int i=0;i<3;i++){
   Ledger candidate=l.withoutAccount(i);
   assert candidate.balance(-1)==l.balance(-1)-l.balance(i);
   assert Ledger.remap(-1,i)==-1&&Ledger.remap(i,i)==-1;
   for(int n=0;n<3;n++)if(n!=i){
    int mapped=Ledger.remap(n,i);
    assert candidate.names.get(mapped).equals(l.names.get(n));
    assert candidate.balance(mapped)==l.balance(n);
   }
   assert Arrays.equals(l.encode(),original);
  }
  Ledger next=l.withoutAccount(1);
  assert next.plan.reserved(1)==500&&next.plan.reserved(0)==0;
  assert next.names.equals(Arrays.asList("Left","Right"));
  assert next.entries.size()==7;
  assert next.entries.get(2).type==Ledger.TRANSFER_IN&&next.entries.get(2).a==1;
  assert next.entries.get(3).type==Ledger.TRANSFER_OUT&&next.entries.get(3).a==0;
  assert next.entries.get(4).a==1&&next.entries.get(4).b==0;
  for(Ledger.Entry e:next.entries)assert !e.note.contains("private")&&!e.note.contains("removed");
  Plan.Snapshot plan=new Plan.Snapshot(next,today);
  assert plan.spent==500&&plan.owed==100&&plan.saved==500&&plan.budget==50000&&plan.bills==100;
  Vault key=new Vault("deletion fixture".toCharArray(),null);
  Ledger restored=key.read(key.seal(next));
  assert restored.balance(-1)==next.balance(-1);
  restored.open("Middle",0);assert restored.balance(2)==0;
  Ledger one=restored.withoutAccount(2).withoutAccount(0);
  assert one.balance(0)==l.balance(2);
  Ledger none=one.withoutAccount(0);
  assert none.names.isEmpty()&&none.entries.isEmpty()&&none.balance(-1)==0;
  assert none.plan.goals.get(0).held(-1)==500;
  assert none.debts.size()==1&&none.plan.goals.get(0).saved==500;
  none.open("New",100);assert key.read(key.seal(none)).balance(-1)==100;
  key.clear();System.out.println("Account deletion, transfer continuity, index remapping and encrypted reload passed");
 }
 public static void main(String[] args)throws Exception{
  deletionTests();
  BackGuard exit=new BackGuard();
  assert !exit.confirm(0);
  assert !exit.confirm(2001);
  assert exit.confirm(4001);
  assert !exit.confirm(4100);
  exit.reset();assert !exit.confirm(4300);
  assert exit.confirm(4500);
  assert !exit.confirm(4600);
  System.out.println("Double-back timing and reset checks passed");
  Ledger l=new Ledger();l.open("SBI",3200000);l.open("HDFC",1425000);l.open("Cash",200000);
  l.add(2,0,-1,50000,"Petrol");l.add(3,0,1,200000,"");
  assert l.balance(-1)==4775000&&l.balance(0)==2950000&&l.balance(1)==1625000;
  l.add(1,2,-1,Ledger.parse("25.25"),"Refund");assert l.balance(-1)==4777525;
  try{l.add(3,0,0,100,"");throw new Error();}catch(IllegalArgumentException ok){}
  try{Ledger.parse("1.234");throw new Error();}catch(IllegalArgumentException ok){}
  byte[] empty=l.encode();
  java.io.ByteArrayOutputStream planBytes=new java.io.ByteArrayOutputStream();
  l.plan.write(new java.io.DataOutputStream(planBytes));
  Ledger previous=Ledger.decode(Arrays.copyOf(empty,empty.length-planBytes.size()-4));
  assert previous.balance(-1)==4777525&&previous.debts.isEmpty();
  Ledger.Debt received=new Ledger.Debt("Sam","Lunch",true,50025,1234);
  Ledger.Debt borrowed=new Ledger.Debt("Ria","Taxi",false,20000,1235);
  l.debts.add(received);l.debts.add(borrowed);received.pay(10000);
  assert l.outstanding(true)==40025&&l.outstanding(false)==20000;
  try{received.pay(40026);throw new Error();}catch(IllegalArgumentException ok){}
  try{borrowed.pay(0);throw new Error();}catch(IllegalArgumentException ok){}
  borrowed.pay(20000);
  assert borrowed.remaining()==0&&l.outstanding(false)==0&&l.balance(-1)==4777525;
  Vault v=new Vault("a sample password".toCharArray(),null);byte[] file=v.seal(l);
  Ledger restored=v.read(file);
  assert restored.debts.size()==2&&restored.debts.get(0).person.equals("Sam");
  assert restored.outstanding(true)==40025&&restored.debts.get(1).remaining()==0;
  assert !Arrays.equals(file,v.seal(l));
  assert new Vault("a sample password".toCharArray(),file).read(file).balance(-1)==4777525;
  // Exercise the app's wrapped key format independently of Android hardware.
  javax.crypto.KeyGenerator gen=javax.crypto.KeyGenerator.getInstance("AES");
  gen.init(256);javax.crypto.SecretKey device=gen.generateKey();
  javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
  c.init(javax.crypto.Cipher.ENCRYPT_MODE,device);
  byte[] payload=v.wrap(c);assert payload.length==60;
  javax.crypto.spec.GCMParameterSpec spec=new javax.crypto.spec.GCMParameterSpec(128,Arrays.copyOf(payload,12));
  c.init(javax.crypto.Cipher.DECRYPT_MODE,device,spec);
  Vault unlocked=Vault.unwrap(c,payload,file);
  assert unlocked.matches(v)&&unlocked.read(file).balance(-1)==4777525;
  byte[] saved=unlocked.seal(l);unlocked.clear();
  assert new Vault("a sample password".toCharArray(),saved).read(saved).balance(-1)==4777525;
  c.init(javax.crypto.Cipher.DECRYPT_MODE,device,spec);
  payload[30]^=1;
  try{Vault.unwrap(c,payload,file);throw new AssertionError();}catch(javax.crypto.AEADBadTagException ok){}
  System.out.println("Wrapped key, password fallback and tamper tests passed");
  try{new Vault("bad password".toCharArray(),file).read(file);throw new Error();}catch(javax.crypto.AEADBadTagException ok){}
  file[43]^=1;try{v.read(file);throw new Error();}catch(javax.crypto.AEADBadTagException ok){}
  byte[] withDebt=l.encode();
  Ledger old=Ledger.decode(Arrays.copyOf(withDebt,withDebt.length-planBytes.size()));
  assert old.debts.size()==2&&old.outstanding(true)==40025&&old.plan.goals.isEmpty();
  PlanTest.run();
  System.out.println("Ledger, debt, migration, vault, plan and coach tests passed");
 }
}
