package in.pocket.local;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.util.*;
final class Vault {
 private static final SecureRandom rng=new SecureRandom();
 private final byte[] salt=new byte[16];
 private final byte[] key;
 private Vault(byte[] unwrapped,byte[] file){
  if(unwrapped.length!=32||file.length<44)throw new IllegalArgumentException();
  System.arraycopy(file,0,salt,0,16);key=unwrapped.clone();
 }
 boolean matches(Vault candidate){return MessageDigest.isEqual(key,candidate.key);}
 byte[] wrap(Cipher authorized)throws Exception{
  byte[] iv=authorized.getIV();
  if(iv==null||iv.length!=12)throw new GeneralSecurityException();
  authorized.updateAAD(salt);
  byte[] wrapped=authorized.doFinal(key);
  byte[] result=Arrays.copyOf(iv,12+wrapped.length);
  System.arraycopy(wrapped,0,result,12,wrapped.length);return result;
 }
 static Vault unwrap(Cipher authorized,byte[] payload,byte[] file)throws Exception{
  authorized.updateAAD(file,0,16);
  byte[] raw=authorized.doFinal(payload,12,payload.length-12);
  try{return new Vault(raw,file);}finally{Arrays.fill(raw,(byte)0);}
 }
 Vault(char[] password,byte[] saved)throws Exception{
  if(saved==null)rng.nextBytes(salt);
  else System.arraycopy(saved,0,salt,0,16);
  PBEKeySpec spec=new PBEKeySpec(password,salt,600000,256);
  Arrays.fill(password,'\0');
  try{key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
  finally{spec.clearPassword();}
 }
 private Cipher cipher(int mode,byte[] iv)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));return c;
 }
 byte[] seal(Ledger l)throws Exception{
  byte[] iv=new byte[12];rng.nextBytes(iv);
  byte[] data=cipher(Cipher.ENCRYPT_MODE,iv).doFinal(l.encode());
  byte[] out=new byte[28+data.length];System.arraycopy(salt,0,out,0,16);
  System.arraycopy(iv,0,out,16,12);System.arraycopy(data,0,out,28,data.length);return out;
 }
 Ledger read(byte[] file)throws Exception{
  return Ledger.decode(cipher(Cipher.DECRYPT_MODE,Arrays.copyOfRange(file,16,28)).doFinal(file,28,file.length-28));
 }
 void clear(){Arrays.fill(key,(byte)0);}
}
