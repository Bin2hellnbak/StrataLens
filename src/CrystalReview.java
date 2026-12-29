package app.stratalens.offline;

import java.io.*;
import java.util.Arrays;
import static app.stratalens.offline.Matcher.*;

/** One last pass on unanswered mineral scans and ambiguous comparisons.
 * No path here can produce a strong match. */
final class CrystalReview {
 private final int quartz,amethyst,smoky,gypsum;
 private final boolean[] dark,added;
 private final float[] ridge,centres,refs,familyMean,familyWeights;
 private final String[] names;
 final int[] labels;

 CrystalReview(InputStream in,String[] names)throws IOException{
  this.names=names;
  int n=names.length;
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in))){
   if(d.readInt()!=n)throw new IOException("Crystal label mismatch");
   int count=d.readInt();
   if(count<1||count>20000)throw new IOException("Invalid crystal reference count");
   ridge=unpack(d,n*D);centres=unpack(d,n*D);
   labels=new int[count];added=new boolean[n];
   for(int i=0;i<count;i++){
    int k=d.readInt();
    if(k<0||k>=n)throw new IOException("Invalid crystal label");
    added[labels[i]=k]=true;
   }
   refs=unpack(d,count*D);
   familyMean=read(d,D);familyWeights=read(d,4*D);
   if(d.read()!=-1)throw new IOException("Trailing crystal data");
  }
  quartz=id("Quartz");amethyst=id("Amethyst");smoky=id("Smoky Quartz");gypsum=id("Gypsum");
  dark=new boolean[n];
  for(String key:new String[]{"Smoky Quartz","Quartz (Smoky)","Quartz Smoky","Morion","Quartz (Morion)"})
   dark[id(key)]=true;
 }

 private int id(String name)throws IOException{
  int k=Arrays.asList(names).indexOf(name);
  if(k<0)throw new IOException("Missing label "+name);
  return k;
 }

 private float familyScore(float[] x,int k){
  float score=0;
  for(int j=0;j<D;j++)score+=(x[j]-familyMean[j])*familyWeights[k*D+j];
  return score;
 }

 private void compare(Match m,int first,int second){
  if(first==second||names[second].startsWith("Fossil"))return;
  m.compareFirst=first;m.compareSecond=second;
 }

 // near already includes the archive, supplemental mineral and natural records.
 void review(float[] x,float[] near,Match m){
  int top=m.top[0],next=m.top[1];
  if(names[top].startsWith("Fossil")||m.fieldHint>=0)return;
  for(int i=0;i<labels.length;i++){
   int k=labels[i];near[k]=Math.max(near[k],dot(x,refs,i*D));
  }
  for(int k=0;k<dark.length;k++)if(dark[k])near[smoky]=Math.max(near[smoky],near[k]);
  int first=-1,second=-1;
  float[] scores=new float[names.length];
  for(int k=0;k<scores.length;k++){
   scores[k]=.60f*dot(x,ridge,k*D)+.25f*near[k]+.15f*dot(x,centres,k*D);
   if(first<0||scores[k]>scores[first]){second=first;first=k;}
   else if(second<0||scores[k]>scores[second])second=k;
  }
  if(names[first].startsWith("Fossil"))return;
  float best=scores[first],gap=best-scores[second];
  if(m.gypsumComparison){
   if(first==gypsum)m.compareFirst=gypsum;
   return;
  }
  if(m.compareFirst>=0){
   // Retain the original primary lead. Replace a weak alternative only
   // when the new ranking offers materially stronger evidence.
   if(m.compareFirst==smoky&&first==quartz){
    compare(m,smoky,second!=amethyst&&second!=smoky&&scores[second]>.26f?second:quartz);
   }else if(first!=m.compareFirst&&best>=.30f&&best-scores[m.compareSecond]>=.035f){
    compare(m,m.compareFirst,first);
   }
   return;
  }

  boolean darkLead=dark[top]||dark[next];
  boolean purpleLead=top==amethyst||next==amethyst;
  boolean quartzLead=top==quartz||dark[top]||names[top].contains("Quartz");
  float darkWeight=dot(x,ridge,smoky*D);
  if(first==quartz&&best>=.30f&&near[quartz]>=.50f&&gap>=.025f){
   if(purpleLead&&second==amethyst){compare(m,quartz,amethyst);return;}
   if(darkWeight>=.04f&&near[smoky]>=.48f&&(gap>=.04f||darkLead||second==smoky)){
    compare(m,quartz,smoky);return;
   }
   if(quartzLead&&!darkLead&&!purpleLead&&gap>=.05f&&familyScore(x,0)>.30f){
    m.fieldHint=quartz;m.referenceSimilarity=Math.min(1,near[quartz]);return;
   }
  }
  if(first==amethyst&&best>=.32f&&gap>=.04f&&familyScore(x,2)>.30f){
   compare(m,amethyst,quartz);return;
  }
  // A dark variety must have support from both rankings, even if the
  // broader quartz class absorbs the vote in the new ranking.
  if(darkLead&&darkWeight>=.05f&&near[smoky]>=.48f&&
    ((best>=.27f&&(first==quartz||second==quartz||second==smoky))||(dark[top]&&dark[next]))){
   compare(m,quartz,smoky);return;
  }
  if(!added[first]||first==quartz||first==amethyst||names[first].equals("Agate"))return;
  if(best>=.39f&&gap>=.06f&&dot(x,ridge,first*D)>.18f&&near[first]>.63f){
   if(names[first].equals("Microcline")||names[first].equals("Orthoclase")||names[first].equals("Albite")){
    if(gap>=.08f)compare(m,first,second);
   }else if(first==top){
    m.fieldHint=first;m.referenceSimilarity=Math.min(1,near[first]);
   }
  }
 }
}
