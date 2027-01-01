package ir.parsvoice.ime;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;
final class VoiceModelPolicyTest {
    static void check(boolean result,String msg){if(!result)throw new AssertionError(msg);}
    public static void main(String[] args)throws Exception {
        check(VoiceModelPolicy.initial(false,true,false).equals("fa"),"missing ES fallback");
        check(VoiceModelPolicy.initial(true,true,true).equals("es"),"ES preference");
        check(VoiceModelPolicy.next("en",true).equals("es")&&VoiceModelPolicy.next("es",true).equals("fa")&&VoiceModelPolicy.next("en",false).equals("fa"),"switch");
        check(VoiceModelPolicy.model("fa",true).equals(VoiceModelPolicy.MIXED)&&VoiceModelPolicy.model("fa",false).equals(VoiceModelPolicy.LEGACY)&&VoiceModelPolicy.model("en",true).equals(VoiceModelPolicy.LEGACY),"model routing");
        check(!VoiceModelPolicy.detect(true,true,"fa")&&VoiceModelPolicy.detect(true,false,"en")&&!VoiceModelPolicy.detect(true,false,"es"),"auto language only on old FA/EN");
        byte[] bytes="test model archive".getBytes(StandardCharsets.UTF_8);
        MessageDigest md=MessageDigest.getInstance("SHA-1");md.update(("blob "+bytes.length+"\0").getBytes(StandardCharsets.US_ASCII));String hash=ModelArchive.hex(md.digest(bytes));
        File tmp=File.createTempFile("fb-model-",".part");
        try {
            ModelArchive.verify(new ByteArrayInputStream(bytes),tmp,bytes.length,hash,()->false,p->{});
            check(java.util.Arrays.equals(Files.readAllBytes(tmp.toPath()),bytes),"verified bytes");
            boolean failed=false;try{ModelArchive.verify(new ByteArrayInputStream(bytes),tmp,bytes.length,"bad",()->false,p->{});}catch(IOException e){failed=true;}check(failed,"reject wrong hash");
            failed=false;try{ModelArchive.verify(new ByteArrayInputStream(bytes),tmp,bytes.length-1,hash,()->false,p->{});}catch(IOException e){failed=true;}check(failed,"reject oversized response");
            failed=false;try{ModelArchive.verify(new ByteArrayInputStream(bytes),tmp,bytes.length,hash,()->true,p->{});}catch(IOException e){failed=true;}check(failed,"cancellation");
        }finally{tmp.delete();}
        check(!VoiceModelPolicy.available("en",false,false)&&VoiceModelPolicy.next("fa",false,false).equals("fa"),"skip absent models");
        check(VoiceModelPolicy.next("fa",false,true).equals("es"),"Spanish alone");
        System.out.println("PASS voice model selection and archive verification");
    }
}
