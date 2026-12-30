// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Versioned encrypted local export. Salt and IV are fresh for every backup. */
final class BackupCodec {
    static final int MAX=12*1024*1024;
    private static final byte[] MAGIC={'F','B','K',1};
    static byte[] encrypt(byte[] data,char[] password)throws Exception{
        if(password.length<8||data.length>MAX)throw new IllegalArgumentException();
        byte[] salt=new byte[16],iv=new byte[12];SecureRandom random=new SecureRandom();random.nextBytes(salt);random.nextBytes(iv);
        byte[] header=new byte[32];System.arraycopy(MAGIC,0,header,0,4);System.arraycopy(salt,0,header,4,16);System.arraycopy(iv,0,header,20,12);
        byte[] encrypted=cipher(Cipher.ENCRYPT_MODE,password,header).doFinal(data);
        byte[] out=Arrays.copyOf(header,header.length+encrypted.length);System.arraycopy(encrypted,0,out,header.length,encrypted.length);return out;
    }
    static byte[] decrypt(byte[] file,char[] password)throws Exception{
        if(file.length<48||file.length>MAX+48||!Arrays.equals(MAGIC,Arrays.copyOf(file,4)))throw new IllegalArgumentException();
        return cipher(Cipher.DECRYPT_MODE,password,Arrays.copyOf(file,32)).doFinal(file,32,file.length-32);
    }
    private static Cipher cipher(int mode,char[] password,byte[] header)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(password,Arrays.copyOfRange(header,4,20),210000,256);
        byte[] key=null;
        try{
            key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOfRange(header,20,32)));c.updateAAD(header);return c;
        }finally{spec.clearPassword();if(key!=null)Arrays.fill(key,(byte)0);}
    }
}
