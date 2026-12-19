# Keep WorkManager worker class (instantiated reflectively).
-keep class com.tunevault.helper.keepalive.KeepAliveWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
