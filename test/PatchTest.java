package app.stratalens.offline;
import static org.junit.Assert.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.junit.Test;

public class PatchTest {
 static byte[] rebuild(Path file,byte[] patch,int size)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  Patch.apply(file.toString(),new DataInputStream(new ByteArrayInputStream(patch)),out,size);
  return out.toByteArray();
 }
 @Test public void validAndInterruptedUpdates()throws Exception{
  Path installed=Files.createTempFile("stratalens-test",".apk");
  try{
   byte[] model=new byte[131073];new Random(17).nextBytes(model);
   try(ZipOutputStream zip=new ZipOutputStream(Files.newOutputStream(installed))){
    zip.putNextEntry(new ZipEntry("assets/test.bin"));zip.write(model);zip.closeEntry();
   }
   CRC32 crc=new CRC32();crc.update(model);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   try(DataOutputStream d=new DataOutputStream(bytes)){
    d.writeInt(0);d.writeUTF("assets/test.bin");d.writeInt(model.length);d.writeInt((int)crc.getValue());
    d.writeInt(0);d.writeUTF("");
   }
   byte[] patch=bytes.toByteArray();
   assertArrayEquals(model,rebuild(installed,patch,model.length));
   for(int n=0;n<patch.length;n++){
    byte[] shortPatch=Arrays.copyOf(patch,n);
    assertThrows(IOException.class,()->rebuild(installed,shortPatch,model.length));
   }
   assertThrows(IOException.class,()->rebuild(installed,Arrays.copyOf(patch,patch.length+1),model.length));
   assertThrows(IOException.class,()->rebuild(installed,patch,model.length-1));
   patch[patch.length-7]^=1;
   assertThrows(IOException.class,()->rebuild(installed,patch,model.length));
  }finally{Files.deleteIfExists(installed);}
 }
}
