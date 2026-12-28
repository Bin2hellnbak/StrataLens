package app.stratalens.offline;
import java.io.*;

// Uses the same raw feature format as AgreementTest.
public class ToothTest {
 public static void main(String[] args)throws IOException{
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  int negatives=0,falseTeeth=0,sharks=0,gypsumErrors=0;
  for(String file:args)try(DataInputStream d=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
   while(d.available()>0){
    int id=d.readInt();
    Matcher.Match r=m.predict(Matcher.read(d,768));
    if(id>=0&&m.names[id].equals("Fossil · Shark")){
     sharks++;
     if(r.crystal)gypsumErrors++;
    }else{
     negatives++;if(r.tooth)falseTeeth++;
    }
   }
  }
  System.out.println("Tooth specialist false hits "+falseTeeth+"/"+negatives+", selenite overrides on sharks "+gypsumErrors+"/"+sharks);
  if(falseTeeth>0||gypsumErrors>0)throw new AssertionError("Cross-category regression");
 }
}
