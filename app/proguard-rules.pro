# Keep WorkManager worker class (instantiated reflectively).
-keep class com.cookievault.app.keepalive.KeepAliveWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
