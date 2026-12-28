package app.stratalens.offline;
import java.io.*;
import java.util.zip.*;
final class Patch {
 static void copy(InputStream input,OutputStream output,long length)throws IOException{
  byte[] buf=new byte[65536];
  while(length>0){
   int n=input.read(buf,0,(int)Math.min(buf.length,length));
   if(n<0)throw new EOFException();
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
   output.write(buf,0,n);length-=n;
  }
 }
 static void apply(String installed,DataInputStream in,OutputStream out,long left)throws IOException{
  try(ZipFile z=new ZipFile(installed)){
   for(int j=0;j<256;j++){
    int size=in.readInt();
    if(size<0||size>left)throw new IOException();
    copy(in,out,size);left-=size;
    String key=in.readUTF();
    if(key.isEmpty()){
     if(left!=0||in.read()!=-1)throw new IOException();
     return;
    }
    int count=in.readInt();long crc=in.readInt()&0xffffffffL;
    ZipEntry entry=z.getEntry(key);
    if(entry==null||entry.getSize()!=count||entry.getCrc()!=crc||count<1||count>left)throw new IOException();
    try(InputStream src=z.getInputStream(entry)){copy(src,out,count);}
    left-=count;
   }
   throw new IOException();
  }
 }
}
