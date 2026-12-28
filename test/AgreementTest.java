package app.stratalens.offline;
import java.io.*;

// Input records are a big-endian label index (-1 for controls) and 768 raw float features.
public class AgreementTest {
 public static void main(String[] args)throws IOException{
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  for(String file:args){
   int n=0,hints=0,right=0,mal=0,hits=0,falseMal=0,strongMal=0;
   try(DataInputStream d=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
    while(d.available()>0){
     int id=d.readInt();n++;
     Matcher.Match r=m.predict(Matcher.read(d,768));
     boolean target=id>=0&&m.names[id].equals("Malachite");
     if(target)mal++;
     if(r.pair<0&&r.strong()&&target&&r.top[0]==id)strongMal++;
     if(r.supportingPhotos<6)continue;
     if(r.strong()||r.pair>=0||r.crystal)throw new AssertionError("Conflicting result");
     hints++;
     if(r.top[0]==id){right++;if(target)hits++;}
     else if(m.names[r.top[0]].equals("Malachite"))falseMal++;
    }
   }
   System.out.printf("%s n=%d hints=%d right=%d mal=%d strongMal=%d hits=%d falseMal=%d%n",file,n,hints,right,mal,strongMal,hits,falseMal);
  }
 }
}
