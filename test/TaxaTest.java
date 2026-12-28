package app.stratalens.offline;
import java.io.*;
public class TaxaTest {
 static ToothIndex.Candidate named(String name,float score){
  return new ToothIndex.Candidate(name,"","",score);
 }
 public static void main(String[] args)throws IOException{
  if(ToothIndex.suggestion(new ToothIndex.Candidate[]{named("A",.89f),named("B",.87f)})!=null)
   throw new AssertionError("Too close to call");
  if(ToothIndex.suggestion(new ToothIndex.Candidate[]{named("A",.67f),named("B",.42f)})!=null)
   throw new AssertionError("Weak reference");
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(new FileInputStream(args[0])))){
   while(d.available()>0){
    String expected=d.readUTF();
    Matcher.Match r=m.predict(Matcher.read(d,768));
    String label=r.tooth?r.comparison:null;
    System.out.println(expected+" -> "+label+" (tooth specialist "+r.tooth+")");
    if(label!=null&&!expected.equals(label))throw new AssertionError("Incorrect specific suggestion");
   }
  }
 }
}
