package app.stratalens.offline;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

// Replay raw feature vectors through the actual offline Java matcher.
public final class Benchmark {
 static Matcher load()throws Exception{
  Matcher m=new Matcher(new FileInputStream("assets/index.bin"));
  m.taxa=new ToothIndex(new FileInputStream("assets/taxa.dat"));
  m.loadTeeth(new FileInputStream("assets/teeth.dat"));
  m.loadPairs(new FileInputStream("assets/pairs.dat"));
  m.loadCrystals(new FileInputStream("assets/selenite.dat"));
  m.loadShore(new FileInputStream("assets/shore.dat"));
  m.loadMinerals(new FileInputStream("assets/minerals.dat"));
  m.loadNatural(new FileInputStream("assets/natural.dat"));
  m.review=new CrystalReview(new FileInputStream("assets/crystals.dat"),m.names);
  return m;
 }
 public static void main(String[] argv)throws Exception{
  Matcher m=load();
  try(PrintWriter log=new PrintWriter(System.getProperty("cases","/dev/null"),"UTF-8")){
  log.println("batch\trow\texpected\ttier\toutcome\tshown\treferenceSimilarity\tgypsumEvidence");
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
     String shown=v.fieldHint>=0?m.names[v.fieldHint]:v.comparison!=null?v.comparison:m.names[k];
     String tier=accept?"hold":hint||v.fieldHint>=0?"hint":v.compareFirst>=0?"compare":"blank";
     if(tier.equals("blank"))shown="";
     if(tier.equals("compare"))shown=m.names[v.compareFirst]+" | "+m.names[v.compareSecond];
     boolean hit=v.fieldHint>=0?actual==v.fieldHint:v.compareFirst>=0?(actual==v.compareFirst||actual==v.compareSecond):ok;
     String outcome=tier.equals("blank")?"blank":hit?"hit":actual==-2&&v.pair<0&&m.names[k].equals("Fossil · Decapod")?"broader":"wrong";
     log.printf(Locale.ROOT,"%s\t%d\t%s\t%s\t%s\t%s\t%.5f\t%.5f%n",new File(path).getName().split("[.]")[0],total,expected,tier,outcome,shown,v.referenceSimilarity,v.gypsumEvidence);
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
  if(log.checkError())throw new IOException("Could not save cases");
  }
 }
}
