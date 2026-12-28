package app.stratalens.offline;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.database.*;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateFile extends ContentProvider {
 static final Uri URI=Uri.parse("content://app.stratalens.offline.update/StrataLens.apk");
 static File apk(Context c){return new File(c.getCacheDir(),"verified.apk");}
 public boolean onCreate(){return true;}
 public String getType(Uri u){return URI.equals(u)?"application/vnd.android.package-archive":null;}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!URI.equals(uri)||!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri uri,String[] columns,String filter,String[] args,String order){
  if(!URI.equals(uri))return null;
  MatrixCursor out=new MatrixCursor(columns==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:columns);
  MatrixCursor.RowBuilder row=out.newRow();
  for(String key:out.getColumnNames()){
   if(OpenableColumns.DISPLAY_NAME.equals(key))row.add("StrataLens.apk");
   else if(OpenableColumns.SIZE.equals(key))row.add(apk(getContext()).length());else row.add(null);
  }
  return out;
 }
 public int delete(Uri u,String where,String[] a){throw new UnsupportedOperationException();}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String w,String[] a){throw new UnsupportedOperationException();}
}
