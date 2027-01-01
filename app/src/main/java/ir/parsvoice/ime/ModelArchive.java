// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.function.*;
import java.util.zip.GZIPInputStream;

/** Checks the exact Git blob and size pinned in the upstream repository before unpacking. */
final class ModelArchive {
    static final long MAX_UNPACKED=256L*1024*1024;
    static String hex(byte[] bytes){StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
    static void checkCancel(BooleanSupplier cancel)throws IOException{if(cancel.getAsBoolean())throw new InterruptedIOException("cancelled");}
    static void verify(InputStream in,File out,long size,String expected,BooleanSupplier cancel,IntConsumer progress)throws IOException{
        try {
            MessageDigest hash=MessageDigest.getInstance("SHA-1");
            hash.update(("blob "+size+"\0").getBytes(StandardCharsets.US_ASCII));
            long total=0;byte[] b=new byte[65536];int n,last=-1;
            try(FileOutputStream file=new FileOutputStream(out)){
                while((n=in.read(b))!=-1){checkCancel(cancel);total+=n;if(total>size)throw new IOException("model too large");file.write(b,0,n);hash.update(b,0,n);
                    int p=(int)(100*total/size);if(p!=last){progress.accept(p);last=p;}}
                if(total!=size||!hex(hash.digest()).equals(expected))throw new IOException("model integrity check failed");
                file.getFD().sync();
            }
        }catch(NoSuchAlgorithmException e){throw new IOException(e);}
    }
    static void unpack(File archive,File target,BooleanSupplier cancel)throws IOException{
        try(InputStream in=new GZIPInputStream(new FileInputStream(archive));FileOutputStream out=new FileOutputStream(target)){
            byte[] header=new byte[4];new DataInputStream(in).readFully(header);
            if(header[0]!='T'||header[1]!='Z'||header[2]!='F')throw new IOException("invalid TZF header");
            out.write(header);long total=4;byte[] b=new byte[65536];int n;
            while((n=in.read(b))!=-1){checkCancel(cancel);total+=n;if(total>MAX_UNPACKED)throw new IOException("unpacked model too large");out.write(b,0,n);}
            if(total<10000000)throw new IOException("incomplete model");out.getFD().sync();
        }
    }
}
