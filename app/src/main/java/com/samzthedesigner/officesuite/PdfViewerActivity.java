package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.IOException;

/** Local PDF reader backed by Android PdfRenderer. */
public class PdfViewerActivity extends Activity {
 private static final int PICK=8101;
 private ParcelFileDescriptor descriptor;
 private PdfRenderer renderer;
 private ImageView pageImage;
 private TextView pageLabel;
 private int pageIndex=0;
 private Bitmap pageBitmap;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_pdf_viewer);pageImage=findViewById(R.id.pdfPageImage);pageLabel=findViewById(R.id.pdfPageLabel);findViewById(R.id.pdfBack).setOnClickListener(v->finish());findViewById(R.id.pdfOpen).setOnClickListener(v->pick());findViewById(R.id.pdfPrev).setOnClickListener(v->{if(renderer!=null&&pageIndex>0){pageIndex--;render();}});findViewById(R.id.pdfNext).setOnClickListener(v->{if(renderer!=null&&pageIndex<renderer.getPageCount()-1){pageIndex++;render();}});Uri uri=getIntent().getData();if(uri!=null)open(uri);else pick();}
 private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/pdf");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null&&d.getData()!=null){try{getContentResolver().takePersistableUriPermission(d.getData(),d.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}open(d.getData());}}
 private void open(Uri uri){closeRenderer();try{descriptor=getContentResolver().openFileDescriptor(uri,"r");if(descriptor==null)throw new IOException("Unable to open this PDF.");renderer=new PdfRenderer(descriptor);pageIndex=0;render();}catch(Exception e){error("Could not open PDF: "+e.getMessage());}}
 private void render(){if(renderer==null||renderer.getPageCount()==0)return;PdfRenderer.Page page=renderer.openPage(pageIndex);int maxWidth=Math.max(500,getResources().getDisplayMetrics().widthPixels-32);float scale=Math.min(2.2f,maxWidth/(float)page.getWidth());int w=Math.max(1,(int)(page.getWidth()*scale)),h=Math.max(1,(int)(page.getHeight()*scale));Bitmap next=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);next.eraseColor(Color.WHITE);page.render(next,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);page.close();if(pageBitmap!=null)pageBitmap.recycle();pageBitmap=next;pageImage.setImageBitmap(pageBitmap);pageLabel.setText("Page "+(pageIndex+1)+" of "+renderer.getPageCount());((Button)findViewById(R.id.pdfPrev)).setEnabled(pageIndex>0);((Button)findViewById(R.id.pdfNext)).setEnabled(pageIndex<renderer.getPageCount()-1);}
 private void closeRenderer(){if(renderer!=null){renderer.close();renderer=null;}if(descriptor!=null){try{descriptor.close();}catch(Exception ignored){}descriptor=null;}if(pageBitmap!=null){pageBitmap.recycle();pageBitmap=null;}}
 private void error(String m){new AlertDialog.Builder(this).setTitle("PDF reader").setMessage(m).setPositiveButton("OK",null).show();}
 @Override protected void onDestroy(){closeRenderer();super.onDestroy();}
}
