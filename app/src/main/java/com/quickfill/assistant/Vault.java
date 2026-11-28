package com.quickfill.assistant;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
final class Vault {
 private static final String ALIAS="quickfill_profiles_v1";
 private final Context context;
 Vault(Context context){this.context=context;}
 private SecretKey key() throws Exception {
 KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
 if(!ks.containsAlias(ALIAS)){
 KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
 g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());g.generateKey();}
 return (SecretKey)ks.getKey(ALIAS,null);}
 void save(String data)throws Exception{
 Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
 String val=Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(data.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
 if(!context.getSharedPreferences("vault",0).edit().putString("data",val).commit())throw new Exception("Storage failure");}
 String load()throws Exception{
 String val=context.getSharedPreferences("vault",0).getString("data",null);if(val==null)return "[]";
 String[] parts=val.split(":",2);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
 c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
 return new String(c.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);}
 void clear()throws Exception{
 if(!context.getSharedPreferences("vault",0).edit().clear().commit())throw new Exception("Storage failure");
 KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(ALIAS);}
}
