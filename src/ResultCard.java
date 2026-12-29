package app.stratalens.offline;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.Locale;

final class ResultCard {
 final Main a;
 final TextView percent,wiki,compare;
 ToothIndex.Candidate[] choices;
 final LinearLayout line;
 String current,details;
 String[] alternatives;
 int target=-1;
 ValueAnimator animation;

 ResultCard(Main main){
  a=main;
  line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
  line.addView(a.name,new LinearLayout.LayoutParams(0,-2,1));
  percent=a.label("",22,a.mint);percent.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  percent.setTypeface(Typeface.DEFAULT_BOLD);percent.setMinHeight(a.dp(48));
  percent.setPadding(a.dp(8),0,0,0);
  percent.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("About this percentage")
    .setMessage(details).setPositiveButton("Close",null).show());
  line.addView(percent);a.card.addView(line);
  wiki=a.label("Wikipedia ↗",15,a.mint);
  wiki.setMinHeight(a.dp(48));wiki.setGravity(Gravity.CENTER_VERTICAL);
  wiki.setOnClickListener(v->learn());
  LinearLayout links=new LinearLayout(a);
  links.addView(wiki,new LinearLayout.LayoutParams(0,-2,1));
  compare=a.label("Compare teeth",15,a.mint);
  compare.setMinHeight(a.dp(48));compare.setGravity(Gravity.CENTER_VERTICAL);
  compare.setOnClickListener(v->compare());
  links.addView(compare);a.card.addView(links);
  clear();
 }
 void clear(){
  if(animation!=null)animation.cancel();
  alternatives=null;current=null;target=-1;choices=null;compare.setVisibility(View.GONE);
  percent.setVisibility(View.GONE);wiki.setVisibility(View.GONE);
 }
 void show(String label,Matcher.Match m,boolean strong,boolean fossil){
  alternatives=null;wiki.setText("Wikipedia ↗");
  choices=m.choices;
  compare.setVisibility(choices==null?View.GONE:View.VISIBLE);
  boolean visual=m.tooth||m.crystal||m.pair>=0;
  int value;
  if(m.fieldHint>=0){
   value=Math.round(100*m.referenceSimilarity);
   details="Similarity to a labelled mineral photo. This is a tentative comparison. Colour, lighting and the surrounding rock can all affect it.";
   visual=true;
  }else if(m.consensus){
   value=Math.round((m.expanded?m.referenceSimilarity:m.similarity)*100);
   details="Two rankings agree on this suggestion. The percentage measures visual similarity to the closest photo of this label. Try another angle.";
   visual=true;
  }else if(visual){
   value=Math.max(0,Math.min(100,Math.round(m.referenceSimilarity*100)));
   details=m.shore?"Visual resemblance to a coastal fossil reference. The material and species need separate checks.":m.tooth?"Similarity to a shark tooth reference. A photo cannot establish species or fossil age.":"Visual similarity to a reference photo. This score cannot establish composition or confirm both minerals in a pair.";
  }else{
   // Test/Calibration.java groups. Pool sparse high-margin mineral bins.
   int correct,total;
   if(!strong){correct=61;total=68;}
   else if(fossil){correct=265;total=265;}
   else if(m.margin<.12f){correct=98;total=103;}
   else{correct=113;total=117;}
   value=(correct+1)*100/(total+2);
   details=correct+" of "+total+" comparable results were correct in internal photo tests. The estimate uses a small correction for sample size. It describes a group of scans, not certainty about this specimen. Field accuracy may be lower.";
  }
  a.state.setText((strong?"":"UNCERTAIN · ")+(visual?"VISUAL SIMILARITY":"TEST ESTIMATE"));
  if(m.tooth&&m.comparison!=null)a.state.setText("SHARK TOOTH · SIMILAR TO");
  a.name.setText(label);a.hint.setVisibility(View.GONE);
  wiki.setVisibility(View.VISIBLE);percent.setVisibility(View.VISIBLE);
  percent.setContentDescription(value+" percent. "+a.state.getText()+". Tap for details.");
  if(label.equals(current)&&target==value)return;
  int start=label.equals(current)&&target>=0?target:0;
  current=label;target=value;
  if(animation!=null)animation.cancel();
  percent.setText(start+"%");
  animation=ValueAnimator.ofInt(start,value);
  animation.setDuration(start==0?620:220);
  animation.addUpdateListener(v->percent.setText(v.getAnimatedValue()+"%"));
  animation.start();
 }
 void compare(){
  if(choices==null)return;
  ToothIndex.Candidate[] snapshot=choices;
  String[] rows=new String[snapshot.length];
  for(int i=0;i<rows.length;i++)rows[i]=snapshot[i].name+"   ·   "+Math.round(100*snapshot[i].similarity)+"%";
  new AlertDialog.Builder(a).setTitle("Closest tooth references")
   .setItems(rows,(d,i)->record(snapshot[i]))
   .setNegativeButton("Close",null).show();
 }
 void record(ToothIndex.Candidate c){
  boolean uk=c.url.contains("ukfossils.co.uk");
  String origin=uk?"UK Fossils · "+(c.url.contains("warden-point")?"Warden Point":"Herne Bay"):"Museum record · GBIF";
  String tip="Compare crown width, cutting edges, side cusplets and the shape of the root. Tooth position and wear can change the outline.";
  if(c.name.equals("Otodus")||c.name.equals("Otodus obliquus"))
   tip="Compare the broad triangular crown, smooth edges, side cusplets and thick root. A worn or incomplete root makes identification harder.";
  if(c.name.startsWith("Striatolamia"))
   tip="Look for a narrow pointed crown and fine ridges on its inner face. Compare the side cusplets and root from both sides.";
  new AlertDialog.Builder(a).setTitle(c.name)
   .setMessage(origin+"\n"+c.source+"\n\n"+tip+"\n\nSimilarity measures resemblance to a reference photo. It cannot confirm species or age.")
   .setPositiveButton("Source ↗",(d,i)->browse(Uri.parse(c.url)))
   .setNeutralButton("Wikipedia ↗",(d,i)->open(c.name))
   .setNegativeButton("Back",(d,i)->compare()).show();
 }
 void options(String first,String second){
  clear();
  alternatives=new String[]{first,second};
  a.state.setText("UNCERTAIN · COMPARE");
  // A variety and its parent are compatible. Explain what is uncertain.
  String title=first+" or "+second+"?";
  if(first.equals("Quartz")||second.equals("Quartz")){
   String variety=first.equals("Quartz")?second:first;
   if(variety.equals("Smoky Quartz"))title="Quartz · possibly smoky";
   if(variety.equals("Amethyst"))title="Quartz · possibly amethyst";
  }else if(first.equals("Gypsum")&&second.equals("Selenite (gypsum)")){
   title="Gypsum · possibly selenite";
  }
  a.name.setText(title);
  a.hint.setVisibility(View.GONE);
  wiki.setText("Compare features");wiki.setVisibility(View.VISIBLE);
 }
 static String clue(String label){
  switch(label){
   case "Quartz":return "Look for six-sided crystals ending in points. Broken surfaces often curve.";
   case "Amethyst":return "Purple quartz. Look for pointed tips and bands of colour inside individual crystals.";
   case "Fluorite":return "Look for cubes, flat square faces or triangular cleavage surfaces. Colour varies widely.";
   case "Calcite":return "Watch for slanted, box-like cleavage or pointed dogtooth crystals.";
   case "Jasper":return "Usually opaque with a fine grain. Patterns may be mottled, streaked or broken into angular patches.";
   case "Agate":return "Look for curved bands and translucent edges when backlit.";
   case "Pyrite":return "Pale brass-coloured, often with fine parallel lines across cube faces.";
   case "Chalcopyrite":return "Typically a deeper brass yellow with patches of iridescent tarnish.";
   case "Malachite":return "Look for alternating light and dark green bands or rounded growths.";
   case "Smoky Quartz":return "Look for brown or grey colour within a six-sided prism with a pointed end. A warm light can make clear quartz look brown.";
   case "Selenite (gypsum)":case "Gypsum":return "Look for transparent blades, layered sheets or a silky fibrous texture.";
   default:return "Compare the shape of individual crystals, their edges and surface lustre in daylight.";
  }
 }
 void learn(){
  if(alternatives!=null){
   String[] pair=alternatives;
   new AlertDialog.Builder(a).setTitle("Compare features")
    .setMessage(pair[0]+"\n"+clue(pair[0])+"\n\n"+pair[1]+"\n"+clue(pair[1])+"\n\nBoth are visual leads. Other minerals can look similar.")
    .setPositiveButton("Wikipedia ↗",(d,i)->new AlertDialog.Builder(a).setItems(pair,(v,j)->open(pair[j])).show())
    .setNegativeButton("Close",null).show();
   return;
  }
  if(current==null)return;
  String[] choices=current.split(" [+] ");
  if(choices.length==1){open(choices[0]);return;}
  new AlertDialog.Builder(a).setTitle("View on Wikipedia").setItems(choices,(d,i)->open(choices[i])).show();
 }
 static Uri article(String label){
  String key=label.toLowerCase(Locale.ROOT);
  String title;
  switch(key){
   case "fossil palm fruit (nypa)":title="Nypa fruticans";break;
   case "fossil wood":title="Fossil wood";break;
   case "fish vertebra":title="Vertebra";break;
   case "fossil burrow":title="Trace fossil";break;
   case "fossil crab":title="Crab";break;
   case "fossil lobster":title="Lobster";break;
   case "fossil gastropod":title="Gastropoda";break;
   case "fossil brachiopod":title="Brachiopod";break;
   case "nautiloid":title="Nautiloid";break;
   case "shipworm tubes":title="Shipworm";break;
   case "baryte": case "barite":title="Baryte";break;
   case "smoky quartz":title="Smoky quartz";break;
   case "selenite (gypsum)":title="Selenite (mineral)";break;
   case "ammonite":title="Ammonoidea";break;
   case "belemnite":title="Belemnitida";break;
   case "leaf":title="Paleobotany";break;
   case "sea star":title="Starfish";break;
   case "sea urchin":title="Sea urchin";break;
   case "decapod":title="Decapoda";break;
   case "otodus":title="Otodus";break;
   case "otodus megalodon":title="Megalodon";break;
   case "shark tooth":case "shark":title="Shark tooth";break;
   case "malachite":case "calcite":case "quartz":case "pyrite":case "gypsum":
   case "trilobite":case "bivalve":case "brachiopod":case "crinoid":case "coral":
   case "gastropod":case "bryozoan":case "chrysocolla":
    title=Character.toUpperCase(key.charAt(0))+key.substring(1);break;
   default:return Uri.parse("https://en.wikipedia.org/wiki/Special:Search").buildUpon().appendQueryParameter("search",label).build();
  }
  return Uri.parse("https://en.wikipedia.org/wiki/").buildUpon().appendPath(title.replace(' ','_')).build();
 }
 void open(String label){browse(article(label));}
 void browse(Uri uri){
  try{a.startActivity(new Intent(Intent.ACTION_VIEW,uri));}
  catch(ActivityNotFoundException e){a.message("No browser available");}
 }
}
