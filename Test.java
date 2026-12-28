package in.pocket.local;
import java.util.*;
class Test{
 public static void main(String[] args)throws Exception{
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
  Ledger previous=Ledger.decode(Arrays.copyOf(empty,empty.length-28));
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
  Ledger old=Ledger.decode(Arrays.copyOf(withDebt,withDebt.length-24));
  assert old.debts.size()==2&&old.outstanding(true)==40025&&old.plan.goals.isEmpty();
  PlanTest.run();
  System.out.println("Ledger, debt, migration, vault, plan and coach tests passed");
 }
}
