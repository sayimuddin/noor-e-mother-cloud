package com.nooremother.nativebridge

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Tap-to-talk voice interface. It never starts an always-on microphone session. */
class JarvisVoice(private val context:Context, private val onText:(String)->Unit, private val onError:(String)->Unit): TextToSpeech.OnInitListener {
    private var tts:TextToSpeech?=TextToSpeech(context,this)
    private var recognizer:SpeechRecognizer?=null
    fun speakBengali(text:String) { tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"noor-${System.currentTimeMillis()}") }
    override fun onInit(status:Int) { if(status==TextToSpeech.SUCCESS) {
        val locale=Locale("bn","IN"); val result=tts?.setLanguage(locale)
        tts?.setSpeechRate(0.92f); tts?.setPitch(1.04f)
        val female=tts?.voices?.firstOrNull { it.locale.language=="bn" && (it.name.contains("female",true)||it.name.contains("woman",true)) }
        if(female!=null) tts?.voice=female
        if(result==TextToSpeech.LANG_MISSING_DATA || result==TextToSpeech.LANG_NOT_SUPPORTED) onError("এই ডিভাইসে বাংলা TTS voice নেই")
    } }
    fun listenOnce() {
        if(!SpeechRecognizer.isRecognitionAvailable(context)){onError("Speech recognition service unavailable");return}
        recognizer?.destroy(); recognizer=SpeechRecognizer.createSpeechRecognizer(context)
        recognizer?.setRecognitionListener(object:RecognitionListener {
            override fun onResults(results:Bundle?){ val text=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull(); if(text!=null) onText(text) }
            override fun onError(error:Int){onError("Voice recognition error: $error")}
            override fun onReadyForSpeech(params:Bundle?){}; override fun onBeginningOfSpeech(){}; override fun onRmsChanged(rms:Float){}; override fun onBufferReceived(buffer:ByteArray?){}; override fun onEndOfSpeech(){}; override fun onPartialResults(partialResults:Bundle?){}; override fun onEvent(eventType:Int,params:Bundle?){}
        })
        val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-IN"); putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false) }
        recognizer?.startListening(i)
    }
    fun close(){recognizer?.destroy();recognizer=null;tts?.stop();tts?.shutdown();tts=null}
}
