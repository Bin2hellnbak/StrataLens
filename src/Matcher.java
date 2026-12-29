package app.stratalens.offline;

import java.io.*;
import java.util.*;

final class Matcher {
 final String[] names;
 final float[] mean, weights, refs;
 final int[] labels, counts;
 static final int D=768;
 private float[] crystalWeights,crystalRefs;
 private int selenite=-1,shark=-1;
 CrystalReview review;
 ToothIndex taxa;
 private float[] toothWeights,toothRefs;
 void loadTeeth(InputStream in)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in))){
   int views=d.readInt();
   if(views<9||views%3!=0)throw new IOException("Invalid tooth index");
   toothWeights=read(d,D);toothRefs=read(d,D*views);
   for(int i=0;i<names.length;i++)if(names[i].equals("Fossil · Shark"))shark=i;
   if(shark<0)throw new IOException("Missing tooth label");
  }
 }
 private void tooth(float[] x,Match m){
  float affinity=dot(x,toothWeights,0);
  if(affinity<.10f)return;
  ToothIndex.Candidate[] choices=taxa==null?null:taxa.nearest(x);
  String specific=ToothIndex.suggestion(choices);
  boolean close=specific!=null&&choices[0].similarity>=.92f;
  if(!close&&affinity<.22f)return;
  // Group three views per specimen, then require three distinct neighbours.
  float first=0,second=0,third=0;
  for(int j=0;j<toothRefs.length;j+=3*D){
   float v=Math.max(dot(x,toothRefs,j),Math.max(dot(x,toothRefs,j+D),dot(x,toothRefs,j+2*D)));
   if(v>first){third=second;second=first;first=v;}
   else if(v>second){third=second;second=v;}
   else third=Math.max(v,third);
  }
  if(!close&&(third<.32f||first<.37f))return;
  m.choices=choices;
  m.comparison=specific;
  m.tooth=true;m.top[0]=shark;m.referenceSimilarity=specific==null?first:choices[0].similarity;
  m.tentative=!close&&(affinity<.30f||third<.37f);
 }
 int extra,additional,shoreCount;
 String[] shoreLabels={};
 private float[][] shoreViews;
 void loadShore(InputStream in)throws IOException{
  try(DataInputStream data=new DataInputStream(new BufferedInputStream(in))){
   int count=data.readInt();
   shoreLabels=new String[count];shoreViews=new float[count][];
   for(int i=0;i<count;i++){
    shoreLabels[i]=data.readUTF();shoreCount+=data.readInt();
    shoreViews[i]=read(data,D*data.readInt());
   }
  }
 }
 private void coast(float[] x,float baseline,Match m){
  int best=-1;float first=0,second=baseline;
  for(int i=0;i<shoreLabels.length;i++){
   float nearest=0;
   for(int off=0;off<shoreViews[i].length;off+=D)
    nearest=Math.max(nearest,dot(x,shoreViews[i],off));
   if(nearest>first){second=Math.max(first,second);first=nearest;best=i;}
   else second=Math.max(second,nearest);
  }
  if(best<0)return;
  boolean close=first>=.80f&&first-second>=.025f;
  boolean crab=shoreLabels[best].equals("Fossil crab")&&first>=.70f&&first-second>=.065f;
  if(!close&&!crab)return;
  m.pair=associations.length+best;
  m.shore=true;m.comparison=shoreLabels[best];m.referenceSimilarity=first;
 }
 private boolean supportsComponent(String component,Match m){
  for(int k:m.top)if(names[k].equalsIgnoreCase(component))return true;
  // An independent single-mineral field reference can corroborate a pair.
  for(String label:associations)if(label.equalsIgnoreCase(component))return true;
  return false;
 }
 String[] associations=new String[0];
 int[] specimens;
 private float[][] views;
 void loadPairs(InputStream in)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in))){
   int n=d.readInt();
   associations=new String[n];specimens=new int[n];views=new float[n][];
   for(int i=0;i<n;i++){
    associations[i]=d.readUTF();
    additional+=specimens[i]=d.readInt();
    views[i]=read(d,D*d.readInt());
   }
  }
 }
 // Require separation from both the original library and other associations.
 // Multiple crops of the same image count as a single vote.
 private void association(float[] x,float baseline,Match result){
  int index=-1,runner=-1;
  float best=0,second=0;
  for(int i=0;i<views.length;i++){
   float value=0;
   for(int j=0;j<views[i].length;j+=D)value=Math.max(value,dot(x,views[i],j));
   if(value>best){runner=index;second=best;best=value;index=i;}
   else if(value>second){runner=i;second=value;}
  }
  result.referenceSimilarity=best;
  if(best>=.75f&&best>Math.max(baseline,second)+.05f){
   result.pair=index;
   result.comparison=associations[index];
  }else if(best>=.60f&&best>baseline+.02f&&second>.46f){
   // A weaker comparison can suggest only the component shared by two labels.
   for(String a:associations[index].split(" [+] "))for(String b:associations[runner].split(" [+] ")){
    if(a.equalsIgnoreCase(b)&&supportsComponent(a,result)){
     result.pair=index;
     result.comparison=Character.toUpperCase(a.charAt(0))+a.substring(1);
     return;
    }
   }
  }
 }
 void loadCrystals(InputStream in)throws IOException{
  try(DataInputStream data=new DataInputStream(new BufferedInputStream(in))){
   extra=data.readInt();
   int examples=data.readInt();
   crystalWeights=read(data,D);
   crystalRefs=read(data,D*examples);
   for(int i=0;i<names.length;i++)if(names[i].equals("Gypsum Selenite")){
    selenite=i;
    names[i]="Selenite (gypsum)";
    counts[i]+=extra;
   }
   if(selenite<0)throw new IOException("Missing label");
  }
 }
 Matcher(InputStream in) throws IOException {
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in,131072))){
   int n=d.readInt(),m=d.readInt();
   names=new String[n]; counts=new int[n];
   for(int i=0;i<n;i++) names[i]=d.readUTF();
   mean=read(d,D); weights=read(d,n*D); refs=read(d,m*D);
   labels=new int[m];
   for(int j=0;j<m;j++) counts[labels[j]=d.readInt()]++;
  }
 }
 static float[] read(DataInputStream d,int n)throws IOException {
  float[] a=new float[n];for(int i=0;i<n;i++)a[i]=d.readFloat();return a;
 }
 static float dot(float[] a,float[] b,int off) {
  float sum=0;for(int j=0;j<D;j++)sum+=a[j]*b[j+off];return sum;
 }
 private float[] expandedWeights,centroids,expandedRefs;
 int[] extraLabels=new int[0],extraCounts;
 static float[] unpack(DataInputStream data,int n)throws IOException {
  byte[] bytes=new byte[n];data.readFully(bytes);
  float[] v=new float[n];
  for(int i=0;i<n;i++)v[i]=bytes[i]/512f;
  return v;
 }
 void loadMinerals(InputStream in)throws IOException{
  try(DataInputStream data=new DataInputStream(new BufferedInputStream(in))){
   int n=data.readInt(),count=data.readInt();
   if(n!=names.length||count<1||count>20000)throw new IOException("Mineral index mismatch");
   expandedWeights=unpack(data,n*D);centroids=unpack(data,n*D);
   extraCounts=new int[n];extraLabels=new int[count];
   for(int i=0;i<count;i++){
    int k=data.readInt();
    if(k<0||k>=n)throw new IOException("Unknown mineral index");
    extraCounts[k]++;extraLabels[i]=k;
   }
   expandedRefs=unpack(data,count*D);
  }
 }
 // Only supplement an unanswered scan. Preserve the original score and hold decision.
 private static void vote(float similarity,int k,float[] distances,int[] neighbors){
  if(similarity<=distances[9])return;
  int pos=9;
  while(pos>0&&similarity>distances[pos-1]){
   distances[pos]=distances[pos-1];neighbors[pos]=neighbors[pos-1];pos--;
  }
  distances[pos]=similarity;neighbors[pos]=k;
 }
 private void mineralHint(float[] x,float[] nearest,Match m,float[] distances,int[] neighbors){
  int k=m.top[0];
  if(expandedRefs==null||names[k].startsWith("Fossil")||counts[k]+extraCounts[k]<4)return;
  // Agate had repeated false positives on other banded stones. Selenite
  // already has a dedicated classifier with separate fossil checks.
  if(k==selenite||names[k].equals("Agate"))return;
  float weight=dot(x,expandedWeights,k*D);
  if(weight<.18f)return;
  m.checkedExpanded=true;
  for(int i=0;i<extraLabels.length;i++){
   int l=extraLabels[i];
   float value=dot(x,expandedRefs,i*D);
   nearest[l]=Math.max(nearest[l],value);
   vote(value,l,distances,neighbors);
  }
  int support=0;
  for(int id:neighbors)if(id==k)support++;
  if(support<4||nearest[k]<.48f)return;
  float score=.35f*nearest[k]+.45f*weight+.20f*dot(x,centroids,k*D);
  for(int i=0;i<names.length;i++)if(i!=k){
   float other=dot(x,expandedWeights,i*D);
   if(weight-other<.05f||score-(.35f*nearest[i]+.45f*other+.20f*dot(x,centroids,i*D))<.080f)return;
  }
  m.consensus=true;m.expanded=true;m.referenceSimilarity=nearest[k];
 }
 // A second classifier for common natural specimens. Archive scores and hold
 // thresholds stay independent of these more permissive comparison results.
 int[] naturalIds,fieldIds,naturalCounts;
 private int[] focusIds;
 private float[] naturalRefs,naturalWeights,centres,fieldRefs;
 void loadNatural(InputStream in)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in))){
   int n=d.readInt(),count=d.readInt();
   if(n<2||n>names.length||count<1||count>20000)throw new IOException("Invalid natural index");
   focusIds=new int[n];naturalCounts=new int[names.length];
   for(int i=0;i<n;i++)focusIds[i]=readId(d);
   naturalWeights=unpack(d,n*D);centres=unpack(d,n*D);
   naturalIds=new int[count];
   for(int i=0;i<count;i++)naturalCounts[naturalIds[i]=readId(d)]++;
   naturalRefs=unpack(d,count*D);
   int p=d.readInt();
   if(p<0||p>1000)throw new IOException("Invalid field index");
   fieldIds=new int[p];fieldRefs=new float[p*3*D];
   for(int i=0;i<p;i++){
    naturalCounts[fieldIds[i]=readId(d)]++;
    System.arraycopy(unpack(d,3*D),0,fieldRefs,i*3*D,3*D);
   }
  }
 }
 private int readId(DataInputStream d)throws IOException{
  int k=d.readInt();
  if(k<0||k>=names.length)throw new IOException("Invalid archive label");
  return k;
 }
 private void field(float[] x,Match m){
  if(naturalRefs==null||names[m.top[0]].startsWith("Fossil"))return;
  float[] field=new float[names.length];
  int best=0;
  for(int i=0;i<fieldIds.length;i++){
   int k=fieldIds[i];
   for(int j=0;j<3;j++)field[k]=Math.max(field[k],dot(x,fieldRefs,(3*i+j)*D));
   if(field[k]>field[best])best=k;
  }
  float runner=0;
  for(int i=0;i<field.length;i++)if(i!=best)runner=Math.max(runner,field[i]);
  m.fieldSimilarity=field[best];
  if(field[best]>=.84f&&field[best]-runner>=.05f){
   m.fieldHint=best;m.referenceSimilarity=Math.min(1,field[best]);return;
  }
 }
 private void natural(float[] x,float[] near,float[] base,Match m){
  if(naturalRefs==null||names[m.top[0]].startsWith("Fossil"))return;
  for(int i=0;i<naturalIds.length;i++){
   int k=naturalIds[i];near[k]=Math.max(near[k],dot(x,naturalRefs,i*D));
  }
  float first=-2,second=-2,weight=0;
  int id=-1;
  for(int i=0;i<focusIds.length;i++){
   int k=focusIds[i];
   float v=dot(x,naturalWeights,i*D);
   float score=.65f*v+.15f*dot(x,centres,i*D)+.20f*near[k];
   if(score>first){second=first;first=score;id=k;weight=v;}
   else second=Math.max(second,score);
  }
  float margin=first-second;
  float gap=m.score-base[id];
  if(names[id].equals("Agate"))return;
  if(weight>=.165f&&margin>=.065f&&first>=.30f&&gap<=.010f&&near[id]>=.54f){
   m.fieldHint=id;m.referenceSimilarity=Math.min(1,near[id]);return;
  }
  // Alternative comparisons never qualify for a single result or auto hold.
  if(weight>=.12f&&first>=.26f&&margin>=.032f&&gap<=.025f&&near[id]>=.5f){
   m.compareFirst=id;
   m.compareSecond=m.top[0]==id?m.top[1]:m.top[0];
   if(names[m.compareSecond].startsWith("Fossil"))m.compareFirst=m.compareSecond=-1;
  }
 }
 static class Match {
  float fieldSimilarity;
  int fieldHint=-1,compareFirst=-1,compareSecond=-1;
  int[] top={-1,-1,-1};
  float similarity,margin,score;
  float referenceSimilarity;
  int pair=-1;
  String comparison;
  ToothIndex.Candidate[] choices;
  boolean checkedExpanded;
  boolean crystal,tooth,shore,consensus,expanded;
  float gypsumEvidence;
  boolean tentative,gypsumComparison;
  int supportingPhotos;
  boolean strong(){return (!crystal||referenceSimilarity>=.80f)&&fieldHint<0&&compareFirst<0&&((crystal||tooth)?!tentative:similarity>=.42f && margin>=.085f && score>=.34f);}
 }
 private void reviewMineral(float[] x,float[] near,Match m,boolean includeNatural){
  if(review==null||m.fieldHint>=0||names[m.top[0]].startsWith("Fossil"))return;
  if(!m.checkedExpanded)for(int i=0;i<extraLabels.length;i++){
   int k=extraLabels[i];near[k]=Math.max(near[k],dot(x,expandedRefs,i*D));
  }
  if(includeNatural)for(int i=0;i<naturalIds.length;i++){
   int k=naturalIds[i];near[k]=Math.max(near[k],dot(x,naturalRefs,i*D));
  }
  review.review(x,near,m);
 }
 Match predict(float[] x){
  for(int offset=0;offset<D;offset+=384){
   double sq=0;
   for(int j=offset;j<offset+384;j++){x[j]-=mean[j];sq+=x[j]*x[j];}
   float scale=(float)(1/Math.sqrt(Math.max(1e-16,2*sq)));
   for(int j=offset;j<offset+384;j++)x[j]*=scale;
  }
  float[] sim=new float[names.length];Arrays.fill(sim,-2);
  double[] pooled=new double[names.length];
  float[] distances=new float[10];Arrays.fill(distances,-2);
  int[] neighbors=new int[10];Arrays.fill(neighbors,-1);
  for(int i=0;i<labels.length;i++){
   int k=labels[i];float similarity=dot(x,refs,i*D);
   sim[k]=Math.max(sim[k],similarity);
   pooled[k]+=Math.exp(40.0*similarity);
   vote(similarity,k,distances,neighbors);
  }
  Match result=new Match();int[] top=result.top;
  float[] scores=new float[names.length];
  for(int k=0;k<names.length;k++){
   scores[k]=(sim[k]+dot(x,weights,k*D))*.5f;
   for(int t=0;t<3;t++)if(top[t]<0||scores[k]>scores[top[t]]){
    for(int j=2;j>t;j--)top[j]=top[j-1];top[t]=k;break;
   }
  }
  result.similarity=sim[top[0]];result.score=scores[top[0]];
  result.margin=result.score-scores[top[1]];
  float nearestBase=0;
  for(float v:sim)nearestBase=Math.max(nearestBase,v);
  field(x,result);
  if(result.fieldHint>=0)return result;
  coast(x,nearestBase,result);
  if(result.shore)return result;
  association(x,nearestBase,result);
  if(result.pair>=0)return result;
  if(shark>=0&&(!result.strong()||top[0]==shark)){
   tooth(x,result);
   if(result.tooth)return result;
  }
  if(selenite>=0 && (!result.strong() || names[top[0]].equals("Gypsum"))){
   float affinity=dot(x,crystalWeights,0);
   result.gypsumEvidence=affinity;
   if(affinity>=.42f&&!names[top[0]].startsWith("Fossil · ")){
    float nearest=0;
    for(int off=0;off<crystalRefs.length;off+=D)nearest=Math.max(nearest,dot(x,crystalRefs,off));
    // A gypsum specialist can mistake other translucent crystals for selenite.
    // Do not override an unrelated lead just because one crop resembles it.
    boolean supported=names[top[0]].equals("Gypsum")||top[0]==selenite;
    if(nearest>=.48f && !supported && nearest<.80f){
     // Keep both interpretations visible. Never promote the specialist
     // alone when the general classifier favours another mineral.
     result.referenceSimilarity=nearest;
     result.compareFirst=top[0];result.compareSecond=selenite;
     result.gypsumComparison=true;
     reviewMineral(x,sim,result,true);
     return result;
    }
    if(nearest>=.80f || (supported&&nearest>=.48f&&!result.strong())){
     int old=top[0];
     if(old!=selenite){
      if(top[1]!=selenite)top[2]=top[1];
      top[1]=old;top[0]=selenite;
     }
     result.crystal=true;
     result.tentative=nearest<.80f||!supported;
     result.referenceSimilarity=nearest;

    }
   }
  }
  // Reference agreement is a clue only. It never changes the lock threshold.
  if(!result.crystal&&!result.strong()&&result.score>=.40f&&result.similarity>=.55f&&result.margin>=.015f){
   for(int label:neighbors)if(label==top[0])result.supportingPhotos++;
  }
  // Agreement with a second ranking that pools evidence from all examples.
  // Use this only as an uncertain hint. It can never trigger a lock.
  if(!result.crystal&&!result.strong()&&result.supportingPhotos<6&&result.score>=.36f&&result.similarity>=.45f&&
     result.margin>=.015f&&counts[top[0]]>=5){
   double leader=0,other=-Double.MAX_VALUE;
   for(int i=0;i<scores.length;i++){
    double ridge=2*scores[i]-sim[i];
    double rank=(Math.log(pooled[i])/40+3*ridge+2*sim[i])/6;
    if(i==top[0])leader=rank;else other=Math.max(other,rank);
   }
   // In small classes a single close neighbour can dominate both
   // rankings. Require a stronger score or at least three local votes.
   int votes=0;
   for(int label:neighbors)if(label==top[0])votes++;
   result.consensus=leader-other>=.075&&
     (counts[top[0]]>=10||result.score>=.40f||votes>=3);
  }
  if(!result.strong()&&!result.crystal&&!result.consensus&&result.supportingPhotos<6)
   mineralHint(x,sim,result,distances,neighbors);
  if(!result.strong()&&!result.crystal&&!result.consensus&&result.supportingPhotos<6){
   natural(x,sim,scores,result);
   reviewMineral(x,sim,result,false);
  }
  return result;
 }
}
