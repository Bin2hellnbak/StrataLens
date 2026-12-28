package app.stratalens.offline;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

// Replay raw feature vectors through the actual offline Java matcher.
public final class Benchmark {
 public static void main(String[] argv)throws Exception{
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  for(String path:argv){
   int pairs=0,bothMiss=0,added=0,missed=0,broad=0,total=0,correct=0,wrong=0,hints=0,badHints=0,top=0;
   String manifest=path.replaceFirst("[.]bin[.]gz$",".tsv");
   List<String> rows=java.nio.file.Files.readAllLines(java.nio.file.Paths.get(manifest));
   InputStream input=new FileInputStream(path);
   if(path.endsWith(".gz"))input=new GZIPInputStream(input);
   try(DataInputStream in=new DataInputStream(new BufferedInputStream(input))){
    while(true){
     int actual;
     try{actual=in.readInt();}catch(EOFException end){break;}
     String expected=actual==-2?"Fossil crab":m.names[actual];
     if(!rows.get(total).startsWith(expected+"\t"))throw new IOException("Mismatched label "+total);
     Matcher.Match v=m.predict(Matcher.read(in,768));total++;
     int k=v.top[0];boolean ok=k==actual;
     if(v.pair>=0)ok=actual==-2&&"Fossil crab".equals(v.comparison);
     if(ok)top++;
     boolean accept=v.pair>=0||(v.strong()&&m.counts[k]>=5);
     boolean hint=!accept&&(v.crystal||v.tooth||v.consensus||v.supportingPhotos>=6);
     if((accept||hint)&&actual==-2&&v.pair<0&&m.names[k].equals("Fossil · Decapod")){broad++;continue;}
     if(v.fieldHint>=0){
      if(accept||hint)throw new AssertionError("Overlapping suggestions");
      if(v.fieldHint==actual)added++;else missed++;
     }
     if(v.compareFirst>=0){
      if(accept||hint||v.fieldHint>=0)throw new AssertionError("Overlapping comparisons");
      if(v.compareFirst==actual||v.compareSecond==actual)pairs++;else bothMiss++;
     }
     if(accept){if(ok)correct++;else wrong++;}
     if(hint){if(ok)hints++;else badHints++;}
    }
   }
   if(total!=rows.size())throw new IOException("Mismatched count");
   System.out.printf(Locale.ROOT,"%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",new File(path).getName(),total,top,correct,wrong,hints,badHints,broad,total-correct-wrong-hints-badHints-broad-added-missed-pairs-bothMiss,added,missed,pairs,bothMiss);
  }
 }
}
