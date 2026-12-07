package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Converts a user-selected image batch into a paginated PDF without a network service. */
public class ImageToolsActivity extends Activity {
    private static final int PICK=7101, CREATE=7102;
    private final ArrayList<Uri> images=new ArrayList<>();
    private TextView count;
    private boolean landscape=false;
    private int paper=0; // 0 A4, 1 A3, 2 Letter
    private int margin=36;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_image_tools);
        count=findViewById(R.id.imageSelectionCount);
        findViewById(R.id.imageToolsBack).setOnClickListener(v->finish());
        findViewById(R.id.pickImages).setOnClickListener(v->pick());
        findViewById(R.id.paperSize).setOnClickListener(v->choosePaper());
        findViewById(R.id.orientation).setOnClickListener(v->{landscape=!landscape;((Button)v).setText(landscape?"Landscape":"Portrait");});
        findViewById(R.id.pageMargins).setOnClickListener(v->chooseMargin());
        findViewById(R.id.makeImagesPdf).setOnClickListener(v->create());
    }
    private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK);}
    private void choosePaper(){new AlertDialog.Builder(this).setTitle("Page size").setSingleChoiceItems(new String[]{"A4","A3","US Letter"},paper,(d,w)->{paper=w;((Button)findViewById(R.id.paperSize)).setText(new String[]{"A4","A3","Letter"}[w]);d.dismiss();}).setNegativeButton("Cancel",null).show();}
    private void chooseMargin(){new AlertDialog.Builder(this).setTitle("Margins").setSingleChoiceItems(new String[]{"Narrow (18 pt)","Normal (36 pt)","Wide (54 pt)"},margin==18?0:margin==54?2:1,(d,w)->{margin=w==0?18:w==2?54:36;d.dismiss();}).setNegativeButton("Cancel",null).show();}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;if(req==PICK){images.clear();if(data.getClipData()!=null){for(int n=0;n<data.getClipData().getItemCount();n++)images.add(data.getClipData().getItemAt(n).getUri());}else if(data.getData()!=null)images.add(data.getData());for(Uri u:images)try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}count.setText(images.size()+" image(s) selected. Order is the selection order.");}else if(req==CREATE)writePdf(data.getData());}
    private void create(){if(images.isEmpty()){new AlertDialog.Builder(this).setMessage("Select one or more images first.").setPositiveButton("OK",null).show();return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/pdf");i.putExtra(Intent.EXTRA_TITLE,"images.pdf");startActivityForResult(i,CREATE);}
    private int[] dimensions(){int w=paper==1?842:paper==2?612:595;int h=paper==1?1191:paper==2?792:842;if(landscape){int t=w;w=h;h=t;}return new int[]{w,h};}
    private void writePdf(Uri destination){if(destination==null)return;PdfDocument pdf=new PdfDocument();try{int[] size=dimensions();int pageNo=0;for(Uri uri:images){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;try(java.io.InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}int sample=1;while(opts.outWidth/sample>2400||opts.outHeight/sample>2400)sample*=2;opts.inJustDecodeBounds=false;opts.inSampleSize=sample;Bitmap bitmap;try(java.io.InputStream in=getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}if(bitmap==null)throw new IllegalArgumentException("An image could not be decoded: "+uri.getLastPathSegment());PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(size[0],size[1],++pageNo).create());float availW=size[0]-2f*margin,availH=size[1]-2f*margin;float scale=Math.min(availW/bitmap.getWidth(),availH/bitmap.getHeight());float w=bitmap.getWidth()*scale,h=bitmap.getHeight()*scale;float left=(size[0]-w)/2f,top=(size[1]-h)/2f;android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG|android.graphics.Paint.ANTI_ALIAS_FLAG);page.getCanvas().drawBitmap(bitmap,null,new Rect((int)left,(int)top,(int)(left+w),(int)(top+h)),paint);pdf.finishPage(page);bitmap.recycle();}
        try(OutputStream out=getContentResolver().openOutputStream(destination,"w")){if(out==null)throw new IllegalStateException("Could not open output PDF.");pdf.writeTo(out);out.flush();}Toast.makeText(this,"Created PDF with "+pageNo+" page(s).",Toast.LENGTH_LONG).show();
    }catch(Exception e){new AlertDialog.Builder(this).setTitle("PDF creation failed").setMessage(e.getMessage()==null?e.toString():e.getMessage()).setPositiveButton("OK",null).show();}finally{pdf.close();}}
}
