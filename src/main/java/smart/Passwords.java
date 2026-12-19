package smart;
import java.security.*;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Passwords {
 static HexFormat hex=HexFormat.of();
 public static String hash(String password){
  if(password==null||password.length()<8||password.length()>64)throw new IllegalArgumentException("密码需为 8 至 64 位");
  byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return hex.formatHex(salt)+":"+digest(password,salt);
 }
 static String digest(String password,byte[] salt){
  try{return hex.formatHex(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(password.toCharArray(),salt,180000,256)).getEncoded());}
  catch(Exception ex){throw new IllegalStateException(ex);}
 }
 static boolean matches(String raw,String stored){
  var v=stored.split(":");return MessageDigest.isEqual(hex.parseHex(v[1]),hex.parseHex(digest(raw,hex.parseHex(v[0]))));
 }
}
