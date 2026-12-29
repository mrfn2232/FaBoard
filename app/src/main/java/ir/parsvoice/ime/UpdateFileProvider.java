// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateFileProvider extends ContentProvider {
    static Uri uri(Context c){return Uri.parse("content://"+c.getPackageName()+".updatefiles/verified.apk");}
    private File file(Uri u){
        if(!uri(getContext()).equals(u))throw new SecurityException("Only the verified APK is exposed");
        return UpdateManager.verifiedFile(getContext());
    }
    @Override public boolean onCreate(){return true;}
    @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new SecurityException("Read-only");return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public String getType(Uri u){file(u);return "application/vnd.android.package-archive";}
    @Override public Cursor query(Uri u,String[] projection,String s,String[] args,String sort){
        File f=file(u);String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
        MatrixCursor result=new MatrixCursor(columns);Object[] row=new Object[columns.length];
        for(int i=0;i<columns.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(columns[i]))row[i]="FaBoard.apk";else if(OpenableColumns.SIZE.equals(columns[i]))row[i]=f.length();}
        result.addRow(row);return result;
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
