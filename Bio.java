package in.pocket.local;

import android.app.Activity;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class Bio {
 private static final String ALIAS="pocket.biometric.v1";
 private static AtomicFile store(Activity a){
  return new AtomicFile(new File(a.getNoBackupFilesDir(),"unlock.bin"));
 }
 static boolean enabled(Activity a){
  return Build.VERSION.SDK_INT>=28&&store(a).getBaseFile().exists();
 }
 private static KeyStore keys()throws Exception{
  KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;
 }
 static void disable(Activity a)throws Exception{
  KeyStore k=keys();if(k.containsAlias(ALIAS))k.deleteEntry(ALIAS);
  store(a).delete();
 }
 private static SecretKey generate()throws Exception{
  KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
  KeyGenParameterSpec.Builder spec=new KeyGenParameterSpec.Builder(ALIAS,
    KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true);
  if(Build.VERSION.SDK_INT>=30)spec.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG);
  else spec.setUserAuthenticationValidityDurationSeconds(-1);
  gen.init(spec.build());return gen.generateKey();
 }
 static void write(Activity a,byte[] wrapped)throws Exception{
  AtomicFile file=store(a);FileOutputStream out=file.startWrite();
  try{out.write(wrapped);file.finishWrite(out);}
  catch(Exception e){file.failWrite(out);throw e;}
 }
 interface Result {
  void authorized(Cipher cipher,byte[] wrapped);
  void failed(String reason);
 }
 static void start(Activity a,boolean setup,CancellationSignal token,Result result)throws Exception{
  if(Build.VERSION.SDK_INT<28)throw new UnsupportedOperationException();
  SystemPrompt.start(a,setup,token,result);
 }
 // Keep Android 9 platform prompt references out of the Android 8 code path.
 private static final class SystemPrompt{
  static void start(Activity a,boolean setup,CancellationSignal token,Result result)throws Exception{
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   byte[] wrapped=setup?null:store(a).readFully();
   if(setup){
    if(enabled(a))throw new IllegalStateException();
    cipher.init(Cipher.ENCRYPT_MODE,generate());
   }else{
    if(wrapped.length!=60)throw new GeneralSecurityException();
    cipher.init(Cipher.DECRYPT_MODE,keys().getKey(ALIAS,null),
      new GCMParameterSpec(128,Arrays.copyOf(wrapped,12)));
   }
   BiometricPrompt.Builder builder=new BiometricPrompt.Builder(a)
     .setTitle(setup?"Enable biometric unlock":"Unlock Pocket")
     .setSubtitle("Confirm your identity on this device")
     .setNegativeButton("Cancel",a.getMainExecutor(),(dialog,i)->result.failed(""));
   if(Build.VERSION.SDK_INT>=30)
    builder.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG);
   builder.build().authenticate(new BiometricPrompt.CryptoObject(cipher),token,a.getMainExecutor(),
    new BiometricPrompt.AuthenticationCallback(){
     public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult auth){
      if(token.isCanceled())return;
      if(auth.getCryptoObject()==null||auth.getCryptoObject().getCipher()!=cipher){
       result.failed("Please use your app password.");return;
      }
      result.authorized(cipher,wrapped);
     }
     public void onAuthenticationError(int code,CharSequence reason){
      if(!token.isCanceled())result.failed(reason.toString());
     }
    });
  }
 }
}
