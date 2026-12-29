package app.stratalens.offline;
import java.io.*;
/** Optional local, unlabelled negative-control replay. No photos are copied. */
public final class Controls {
 public static void main(String[] args)throws Exception{
  Matcher m=Benchmark.load();
  File f=new File(args[0]);
  if(f.length()==0||f.length()%3076!=0)throw new IOException("Bad control set");
  int total=0,named=0,pairs=0;
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){
   while(total<f.length()/3076){
    if(in.readInt()!=-1)throw new IOException("Expected negative label");
    Matcher.Match v=m.predict(Matcher.read(in,768));
    if(v.pair>=0||v.crystal||v.tooth||v.consensus||v.supportingPhotos>=6||v.fieldHint>=0||
       (v.strong()&&m.counts[v.top[0]]>=5))named++;
    if(v.compareFirst>=0)pairs++;
    total++;
   }
  }
  System.out.printf("Negative controls %d, named %d, comparisons %d%n",total,named,pairs);
  if(named+pairs>0)throw new AssertionError("False suggestion on a negative control");
 }
}
