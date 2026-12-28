package app.stratalens.offline;
import java.io.*;

public class Calibration {
 public static void main(String[] args)throws IOException{
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  int[][] totals=new int[6][2];
  for(String file:args)try(DataInputStream d=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
   while(d.available()>0){
    int id=d.readInt();
    Matcher.Match r=m.predict(Matcher.read(d,768));
    if(r.pair>=0||r.crystal||r.tooth)continue;
    int k=r.top[0];
    if(r.strong()&&m.counts[k]>=5||r.supportingPhotos>=6){
     int bin=!r.strong()?0:r.margin<.12f?1:r.margin<.18f?2:r.margin<.25f?3:4;
     if(m.names[k].startsWith("Fossil · ")&&r.strong())bin=5;
     totals[bin][0]++;if(k==id)totals[bin][1]++;
    }
   }
  }
  for(int[] row:totals)System.out.println(row[1]+"/"+row[0]);
 }
}
