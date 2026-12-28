package app.stratalens.offline;
import java.io.*;
public class Rebuild {
 public static void main(String[] args)throws Exception{
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(args[1])));
      OutputStream out=new BufferedOutputStream(new FileOutputStream(args[2]))){
   Patch.apply(args[0],in,out,Long.parseLong(args[3]));
  }
 }
}
