// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.function.*;
import javax.net.ssl.HttpsURLConnection;

final class VoiceModels {
    static final String COMMIT="c2e03f26442ab2e4b9e14c3919a85eede2f86d84";
    static final String FILE="en-es-it-pt.tzf.gz";
    static final long SIZE=32201841;
    static final String BLOB="fa7fd4dd5521159511303a93b307cef17dfbd7b7";
    static final String LEGACY_FILE="en-fa.tzf.gz";
    static final long LEGACY_SIZE=30111631;
    static final String LEGACY_BLOB="7e05ada18689b74815f301c02157c898bbd855a5";
    static File legacy(Context ctx){return new File(ctx.getNoBackupFilesDir(),"tinyasr-v1/en-fa.tzf");}
    static boolean legacyReady(Context ctx){return valid(legacy(ctx));}
    private static boolean valid(File f){return f.isFile()&&f.length()>10000000&&f.length()<=ModelArchive.MAX_UNPACKED;}
    static File spanish(Context ctx){return new File(ctx.getNoBackupFilesDir(),"tinyasr-v1/es-v1-"+COMMIT.substring(0,8)+".tzf");}
    static boolean ready(Context ctx){return valid(spanish(ctx));}
    static synchronized void download(Context ctx,boolean english,BooleanSupplier cancel,IntConsumer progress)throws IOException{
        File model=english?legacy(ctx):spanish(ctx),dir=model.getParentFile();
        String name=english?LEGACY_FILE:FILE,blob=english?LEGACY_BLOB:BLOB;long size=english?LEGACY_SIZE:SIZE;
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("storage unavailable");
        if(dir.getUsableSpace()<size+ModelArchive.MAX_UNPACKED)throw new IOException("فضای آزاد کافی نیست");
        File gz=new File(dir,"voice-download.gz.part"),out=new File(dir,"voice-model.tzf.part");
        String[] urls={"https://raw.githubusercontent.com/dkaraush/tinyasr/"+COMMIT+"/models/"+name,
            "https://media.githubusercontent.com/media/dkaraush/tinyasr/"+COMMIT+"/models/"+name,
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/"+name};
        IOException last=null;
        for(String url:urls){
            HttpsURLConnection conn=null;
            try{
                ModelArchive.checkCancel(cancel);
                conn=(HttpsURLConnection)new URL(url).openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(30000);
                conn.setRequestProperty("Accept-Encoding","identity");conn.setRequestProperty("User-Agent","FaBoard-Model/2.1.6");
                if(conn.getResponseCode()!=200)throw new IOException("HTTP "+conn.getResponseCode());
                try(InputStream in=conn.getInputStream()){ModelArchive.verify(in,gz,size,blob,cancel,progress);}
                ModelArchive.unpack(gz,out,cancel);ModelArchive.checkCancel(cancel);
                Files.move(out.toPath(),model.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                return;
            }catch(IOException e){last=e;if(cancel.getAsBoolean())throw e;}
            finally{if(conn!=null)conn.disconnect();gz.delete();out.delete();}
        }
        throw last==null?new IOException("download failed"):last;
    }
}
