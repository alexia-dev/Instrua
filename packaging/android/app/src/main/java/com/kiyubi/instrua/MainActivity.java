package com.kiyubi.instrua;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
public class MainActivity extends Activity {
  private WebView view;
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    view = new WebView(this);
    setContentView(view);
    view.getSettings().setJavaScriptEnabled(true);
    view.getSettings().setDomStorageEnabled(true);
    view.getSettings().setAllowFileAccess(false);
    view.getSettings().setAllowContentAccess(false);
    view.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    WebViewAssetLoader loader = new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
    view.setWebViewClient(new WebViewClient(){
      @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest request){WebResourceResponse res=loader.shouldInterceptRequest(request.getUrl());return res!=null?res:new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));}
      @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
        Uri url=request.getUrl();
        if("https".equals(url.getScheme()) && "appassets.androidplatform.net".equals(url.getHost()))return false;
        
        return true;
      }
    });
    view.addJavascriptInterface(new ApiBridge(), "InstruaNative");
    view.setWebChromeClient(new WebChromeClient());
    if(state==null || view.restoreState(state)==null)view.loadUrl("https://appassets.androidplatform.net/assets/index.html");
  }
  public static class ApiBridge {
    @JavascriptInterface public String request(String encoded) {
      try {
        org.json.JSONObject p=new org.json.JSONObject(encoded);
        java.net.URL origin=new java.net.URL(p.getString("origin"));
        String path=p.getString("path"), method=p.getString("method");
        if(!"https".equals(origin.getProtocol())||origin.getUserInfo()!=null||origin.getQuery()!=null||origin.getRef()!=null||(!origin.getPath().isEmpty()&&!origin.getPath().equals("/"))||!path.startsWith("/api/v1/")||path.contains("..")||!java.util.Arrays.asList("GET","POST","PATCH").contains(method))throw new Exception("Destino inválido");
        javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(origin.getProtocol(),origin.getHost(),origin.getPort(),path).openConnection();
        try {
          c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);c.setRequestMethod(method);c.setRequestProperty("Accept","application/json");
          String token=p.optString("token","");if(!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);
          if(!method.equals("GET")){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(java.io.OutputStream out=c.getOutputStream()){out.write(p.getString("body").getBytes(java.nio.charset.StandardCharsets.UTF_8));}}
          int code=c.getResponseCode();if(code>=300)throw new Exception("Servidor retornou HTTP "+code);
          java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=c.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>2000000)throw new Exception("Resposta muito grande");out.write(b,0,n);}}
          return new org.json.JSONObject().put("ok",true).put("body",out.toString("UTF-8")).toString();
        } finally { c.disconnect(); }
      } catch(Exception e) {return "{\"ok\":false,\"error\":\"Falha HTTPS ou resposta inválida. Confira o servidor e suas permissões.\"}";}
    }
  }
  @Override public void onSaveInstanceState(Bundle state){view.saveState(state);super.onSaveInstanceState(state);}
  @Override public void onBackPressed(){if(view.canGoBack())view.goBack();else super.onBackPressed();}
}