// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
public final class BackupCodecTest {
    public static void main(String[] args)throws Exception{
        char[] p="test-fixture password".toCharArray();byte[] b="sample fixture".getBytes("UTF-8");
        byte[] e=BackupCodec.encrypt(b,p);
        if(!java.util.Arrays.equals(b,BackupCodec.decrypt(e,p)))throw new AssertionError("round trip");
        if(java.util.Arrays.equals(e,BackupCodec.encrypt(b,p)))throw new AssertionError("randomization");
        e[35]^=1;try{BackupCodec.decrypt(e,p);throw new AssertionError("tamper accepted");}catch(javax.crypto.AEADBadTagException expected){}
        System.out.println("Backup encryption passed");
    }
}
