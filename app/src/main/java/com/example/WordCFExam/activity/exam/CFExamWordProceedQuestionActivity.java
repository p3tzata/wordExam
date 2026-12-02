package com.example.WordCFExam.activity.exam;

import androidx.appcompat.app.AppCompatActivity;

import android.Manifest;
import android.app.Dialog;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.WordCFExam.R;
import com.example.WordCFExam.activity.wordActivity.ShowForeignWordActivity;
import com.example.WordCFExam.activity.wordActivity.ShowNativeWordActivity;
import com.example.WordCFExam.entity.HelpSentence;
import com.example.WordCFExam.entity.Language;
import com.example.WordCFExam.entity.Word;
import com.example.WordCFExam.entity.dto.WordCFExamCross;
import com.example.WordCFExam.entity.dto.TranslationAndLanguages;
import com.example.WordCFExam.entity.exam.CFExamWordQuestionnaireCross;
import com.example.WordCFExam.factory.FactoryUtil;
import com.example.WordCFExam.service.LanguageService;
import com.example.WordCFExam.service.TranslationService;
import com.example.WordCFExam.service.exam.CFExamWordQuestionnaireService;
import com.example.WordCFExam.utitliy.DbExecutor;
import com.example.WordCFExam.utitliy.DbExecutorImp;
import com.example.WordCFExam.utitliy.Session;
import com.example.WordCFExam.utitliy.SessionNameAttribute;
import com.example.WordCFExam.utitliy.SpeechToTextUtil;
import com.example.WordCFExam.utitliy.TextToSpeechUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CFExamWordProceedQuestionActivity extends AppCompatActivity {
    private CFExamWordQuestionnaireCross cfExamQuestionnaireCross;
    private TranslationService translationService;
    private LanguageService languageService;
    private CFExamWordQuestionnaireService cfExamWordQuestionnaireService;
    private TextToSpeechUtil textToSpeechUtil;
    private TextToSpeechUtil foreignSpeechUtil;
    private SpeechToTextUtil speechToTextUtil;
    private static final int REQ_RECORD_AUDIO = 4711;
    private static final double PASS_SCORE = 0.85;
    private List<String> foreignWordList = new ArrayList<>();
    private boolean isTranslateToForeign;
    private CFExamWordQuestionnaireService cfExamQuestionnaireService;
    private Dialog myDialog;
    TranslationAndLanguages translationAndLanguages;
    Language fromLanguage;
    Language toLanguage;
    private List<HelpSentence> helpSentenceList;
    private int curHelpSentence=-1;
    private String defaultHelpButtonText=null;
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                finish();
                return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exam_proceed_question);
        cfExamQuestionnaireCross = (CFExamWordQuestionnaireCross) getIntent().getSerializableExtra("CFExamQuestionnaireCross");
        translationService=FactoryUtil.createTranslationService(getApplication());
        cfExamWordQuestionnaireService=FactoryUtil.createCFExamQuestionnaireService(getApplication());
        languageService=FactoryUtil.createLanguageService(getApplication());
        cfExamQuestionnaireService=FactoryUtil.createCFExamQuestionnaireService(getApplication());
        helpSentenceList=new ArrayList<>();
        TextView tx_examWord = (TextView) findViewById(R.id.tx_examWord);
        TextView tx_examTask = (TextView) findViewById(R.id.tx_examTask);
        tx_examTask.setText(String.format("Translate to %s",cfExamQuestionnaireCross.getLanguage().getLanguageName()));
        tx_examWord.setText(cfExamQuestionnaireCross.getWord().getWordString());
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Translate");
        checkIsTranslateToForeign();
        attachButtonOnClick();
        TextView et_checkAnswer = (TextView) findViewById(R.id.et_checkAnswer);


        et_checkAnswer.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });

        et_checkAnswer.requestFocus();

    }

    private void openHelp(boolean singleTranslation, Word foreignWord) {
        Intent intent;
        if (singleTranslation) {
            intent = new Intent(getApplicationContext(), ShowForeignWordActivity.class);
            intent.putExtra("translationToLanguageID", translationAndLanguages.getNativeLanguage().getLanguageID());
            intent.putExtra("translationFromLanguageID", foreignWord.getLanguageID());
            intent.putExtra("translationAndLanguages", translationAndLanguages);
            intent.putExtra("word", foreignWord);
            startActivity(intent);
            return;
        }
        if (isTranslateToForeign) {
            intent = new Intent(getApplicationContext(), ShowNativeWordActivity.class);
        } else {
            intent = new Intent(getApplicationContext(), ShowForeignWordActivity.class);
        }
        intent.putExtra("toLanguage",translationAndLanguages.getNativeLanguage());
        intent.putExtra("fromLanguage",translationAndLanguages.getForeignLanguage());
        intent.putExtra("translationAndLanguages",translationAndLanguages);
        intent.putExtra("translationToLanguageID", cfExamQuestionnaireCross.getCfExamQuestionnaire().getTargetTranslationLanguageID());
        intent.putExtra("translationFromLanguageID", cfExamQuestionnaireCross.getWord().getLanguageID());
        intent.putExtra("word", cfExamQuestionnaireCross.getWord());
        startActivity(intent);
    }

    private void findTranslationAndLanguage() {

        DbExecutorImp<TranslationAndLanguages> dbExecutor = FactoryUtil.<TranslationAndLanguages>createDbExecutor();
        dbExecutor.execute_(new DbExecutor<TranslationAndLanguages>() {
            @Override
            public TranslationAndLanguages doInBackground() {
                 fromLanguage=languageService.findByID(cfExamQuestionnaireCross.word.getLanguageID());
                 toLanguage=cfExamQuestionnaireCross.getLanguage();
                TranslationAndLanguages translationAndLanguages = new TranslationAndLanguages();
                if (isTranslateToForeign) {
                    translationAndLanguages.setForeignLanguage(toLanguage);
                    translationAndLanguages.setNativeLanguage(fromLanguage);
                } else {
                    translationAndLanguages.setForeignLanguage(fromLanguage);
                    translationAndLanguages.setNativeLanguage(toLanguage);
                }
                translationAndLanguages.setTranslation(null);
                return translationAndLanguages;

            }

            @Override
            public void onPostExecute(TranslationAndLanguages item) {

                    translationAndLanguages = item;

                Language language;
                try {
                    if (isTranslateToForeign) {
                        language =translationAndLanguages.getForeignLanguage();
                    } else {
                        language = translationAndLanguages.getNativeLanguage();
                    }
                    textToSpeechUtil = new TextToSpeechUtil(language, getApplicationContext());
                    foreignSpeechUtil = isTranslateToForeign ? textToSpeechUtil
                            : new TextToSpeechUtil(translationAndLanguages.getForeignLanguage(), getApplicationContext());

                } catch (Exception ex) {
                  ; // Toast.makeText(getApplicationContext(), "Warning: Can not identify Language Locate Tag", Toast.LENGTH_LONG).show();
                }





            }
        });


    }

    private void attachButtonOnClick() {
        TextView et_checkAnswer = (TextView) findViewById(R.id.et_checkAnswer);


        findViewById(R.id.btn_examCheckAnswer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                DbExecutorImp<List<String>> dbExecutor = FactoryUtil.<List<String>>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<List<String>>() {
                    @Override
                    public List<String> doInBackground() {
                        return cfExamQuestionnaireService.examCheckAnswer(isTranslateToForeign,
                                cfExamQuestionnaireCross.getWord(),
                                cfExamQuestionnaireCross.getCfExamQuestionnaire().getTargetTranslationLanguageID(),
                                et_checkAnswer.getText().toString());
                    }

                    @Override
                    public void onPostExecute(List<String> item) {
                        if (item!=null) {
                            //Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();

                            myDialog = new Dialog(CFExamWordProceedQuestionActivity.this);
                            myDialog.setContentView(R.layout.dialog_list_view);
                            DisplayMetrics metrics = getResources().getDisplayMetrics();
                            int width = metrics.widthPixels;
                            int height = metrics.heightPixels;
                            myDialog.getWindow().setLayout((6 * width)/7, (4 * height)/10);

                            ListView resultList = (ListView) myDialog.findViewById(R.id.dialog_list_view_list);
                            final ArrayAdapter<String> adapter = new ArrayAdapter<String>(CFExamWordProceedQuestionActivity.this,
                                    android.R.layout.simple_list_item_1, android.R.id.text1, item);
                            resultList.setAdapter(adapter);
                            myDialog.show();


                        } else {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        }

                    }
                });








            }
        });

        findViewById(R.id.btn_examHelpSound).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                if (helpSentenceList.size()>0) {

                    if (textToSpeechUtil!=null) {
                        StringBuilder stringBuilder = new StringBuilder();
                        StringBuilder stringBuilderToast = new StringBuilder();
                        /*
                        for (int i=0; i<helpSentenceList.size();i++) {

                            textToSpeechUtil.speak(helpSentenceList.get(i).getSentenceString(),"("+(i+1) + "/"+ (helpSentenceList.size()) + ") " +helpSentenceList.get(i).getSentenceString());
                            if (i!=helpSentenceList.size()-1) {
                                textToSpeechUtil.playSilentUtterance(5);
                            }
                        }

                         */

                        textToSpeechUtil.stop();
                        textToSpeechUtil.playSilentUtterance(1);
                        curHelpSentence++;
                        if (curHelpSentence==helpSentenceList.size()) {
                            curHelpSentence=0;
                        }
                        final Button button = findViewById(R.id.btn_examHelpSound);
                        button.setText("("+ (curHelpSentence+1) +"/" + helpSentenceList.size()+") " +defaultHelpButtonText);

                        textToSpeechUtil.speak(helpSentenceList.get(curHelpSentence).getSentenceString(),"("+(curHelpSentence+1) + "/"+ (helpSentenceList.size()) + ") " +helpSentenceList.get(curHelpSentence).getSentenceString());




                    }
                } else {
                    Toast.makeText(getApplicationContext(), "No sound", Toast.LENGTH_SHORT).show();
                }




            }

        });



        findViewById(R.id.btn_examPronounce).setOnClickListener(view -> {
            if (foreignSpeechUtil == null) {
                Toast.makeText(getApplicationContext(), "No sound", Toast.LENGTH_SHORT).show();
                return;
            }
            if (foreignWordList.isEmpty()) {
                Toast.makeText(getApplicationContext(), "No sound", Toast.LENGTH_SHORT).show();
                return;
            }
            foreignSpeechUtil.speakWords(foreignWordList, 700);
        });

        findViewById(R.id.btn_examSpeak).setOnClickListener(view -> startPronunciationPractice());

        findViewById(R.id.btn_examHelp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!isTranslateToForeign) {
                    openHelp(false, null);
                    return;
                }
                DbExecutorImp<List<WordCFExamCross>> dbExecutor = FactoryUtil.<List<WordCFExamCross>>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<List<WordCFExamCross>>() {
                    @Override
                    public List<WordCFExamCross> doInBackground() {
                        return FactoryUtil.createTranslationWordRelationService(getApplication()).translateFromNativeCFExamCross(
                                cfExamQuestionnaireCross.getWord().getWordID(),
                                cfExamQuestionnaireCross.getCfExamQuestionnaire().getTargetTranslationLanguageID());
                    }

                    @Override
                    public void onPostExecute(List<WordCFExamCross> item) {
                        if (item != null && item.size() == 1) {
                            // Copy into a plain Word: the loaded instance is an anonymous, non-serializable subclass.
                            Word source = item.get(0).getWord();
                            Word foreignWord = new Word();
                            foreignWord.setWordString(source.getWordString());
                            foreignWord.setWordFormID(source.getWordFormID());
                            foreignWord.setLanguageID(source.getLanguageID());
                            foreignWord.setProfileID(source.getProfileID());
                            foreignWord.setWordID(source.getWordID());
                            openHelp(true, foreignWord);
                        } else {
                            openHelp(false, null);
                        }
                    }
                });
            }
        });

        findViewById(R.id.btn_examPassedFailTotal).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<Boolean>() {
                    @Override
                    public Boolean doInBackground() {
                        return cfExamQuestionnaireService.examProcessedFailTotal(cfExamQuestionnaireCross.getCfExamQuestionnaire());
                    }

                    @Override
                    public void onPostExecute(Boolean item) {
                        if (!item) {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        } {
                            finish();
                        }

                    }
                });
            }
        });

        findViewById(R.id.btn_examPassedFail).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<Boolean>() {
                    @Override
                    public Boolean doInBackground() {
                        return cfExamQuestionnaireService.examProcessedFail(cfExamQuestionnaireCross.getCfExamQuestionnaire());
                    }

                    @Override
                    public void onPostExecute(Boolean item) {
                        if (!item) {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        } {
                            finish();
                        }

                    }
                });
            }
        });


        findViewById(R.id.btn_examPassedPostpone1w).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<Boolean>() {
                    @Override
                    public Boolean doInBackground() {
                        return cfExamQuestionnaireService.examProcessedPostpone(cfExamQuestionnaireCross.getCfExamQuestionnaire(),10080);
                    }

                    @Override
                    public void onPostExecute(Boolean item) {
                        if (!item) {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        } {
                            finish();
                        }

                    }
                });
            }
        });

        findViewById(R.id.btn_examPassedPostpone4w).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<Boolean>() {
                    @Override
                    public Boolean doInBackground() {
                        return cfExamQuestionnaireService.examProcessedPostpone(cfExamQuestionnaireCross.getCfExamQuestionnaire(),10080*4);
                    }

                    @Override
                    public void onPostExecute(Boolean item) {
                        if (!item) {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        } {
                            finish();
                        }

                    }
                });
            }
        });



        findViewById(R.id.btn_examPassedOK).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {


                DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
                dbExecutor.execute_(new DbExecutor<Boolean>() {
                    @Override
                    public Boolean doInBackground() {
                        return cfExamQuestionnaireService.examProcessedOK(cfExamQuestionnaireCross.getCfExamQuestionnaire());
                    }

                    @Override
                    public void onPostExecute(Boolean item) {
                        if (!item) {
                            Toast.makeText(getApplicationContext(), "Something gone wrong", Toast.LENGTH_SHORT).show();
                        } {
                            finish();
                        }

                    }
                });


            }
        });




    }
    private void hideKeyboardAndClearFocus() {
        View answer = findViewById(R.id.et_checkAnswer);
        // Move focus to the root so Android doesn't hand it straight back to the EditText
        View root = findViewById(R.id.tx_examWord);
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        answer.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(answer.getWindowToken(), 0);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }

    private void startPronunciationPractice() {
        hideKeyboardAndClearFocus();
        if (translationAndLanguages == null || translationAndLanguages.getForeignLanguage() == null
                || foreignWordList.isEmpty()) {
            Toast.makeText(getApplicationContext(), "Not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            return;
        }
        if (!SpeechToTextUtil.isAvailable(this)) {
            Toast.makeText(getApplicationContext(), "Speech recognition not available", Toast.LENGTH_LONG).show();
            return;
        }
        final TextView result = findViewById(R.id.tx_speechResult);
        final Button speakBtn = findViewById(R.id.btn_examSpeak);
        if (speechToTextUtil != null) {
            speechToTextUtil.destroy();
        }
        speechToTextUtil = new SpeechToTextUtil(this,
                translationAndLanguages.getForeignLanguage().getLocaleLanguageTag(),
                new SpeechToTextUtil.Listener() {
                    @Override
                    public void onListening() {
                        speakBtn.setEnabled(false);
                        result.setText("Listening...");
                    }

                    @Override
                    public void onPartial(String text) {
                        result.setText(text);
                    }

                    @Override
                    public void onResults(List<String> candidates) {
                        speakBtn.setEnabled(true);
                        showPronunciationResult(result, candidates);
                    }

                    @Override
                    public void onError(String message) {
                        speakBtn.setEnabled(true);
                        result.setText(message);
                    }
                });
        speechToTextUtil.startListening();
    }

    // Word list: every expected word must be heard. Sentence (more spoken tokens than the words
    // together have): one matching word is enough and the others are not reported as wrong.
    private void showPronunciationResult(TextView result, List<String> candidates) {
        int expectedTokens = 0;
        for (String word : foreignWordList) {
            expectedTokens += SpeechToTextUtil.tokenCount(word);
        }
        List<SpeechToTextUtil.Match> bestMatches = null;
        int bestFound = -1;
        double bestSum = -1;
        String bestCandidate = "";
        for (String candidate : candidates) {
            List<SpeechToTextUtil.Match> matches = new ArrayList<>();
            int found = 0;
            double sum = 0;
            for (String word : foreignWordList) {
                SpeechToTextUtil.Match m = SpeechToTextUtil.findWord(candidate, word);
                matches.add(m);
                sum += m.score;
                if (m.score >= PASS_SCORE) {
                    found++;
                }
            }
            if (found > bestFound || (found == bestFound && sum > bestSum)) {
                bestFound = found;
                bestSum = sum;
                bestMatches = matches;
                bestCandidate = candidate;
            }
        }
        boolean sentence = foreignWordList.size() > 1
                && SpeechToTextUtil.tokenCount(bestCandidate) > expectedTokens;
        StringBuilder sb = new StringBuilder();
        sb.append("Heard: ").append(bestCandidate).append("\n");
        if (!sentence) {
            sb.append(bestFound).append("/").append(foreignWordList.size()).append("\n");
        }
        for (int i = 0; i < foreignWordList.size(); i++) {
            SpeechToTextUtil.Match m = bestMatches.get(i);
            if (m.score >= PASS_SCORE) {
                sb.append("✔ ").append(foreignWordList.get(i)).append("\n");
            } else if (!sentence || bestFound == 0) {
                sb.append("✘ ").append(foreignWordList.get(i)).append("\n");
            }
        }
        result.setText(sb.toString().trim());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startPronunciationPractice();
        } else if (requestCode == REQ_RECORD_AUDIO) {
            Toast.makeText(getApplicationContext(), "Microphone permission denied", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (speechToTextUtil != null) {
            speechToTextUtil.destroy();
        }
        super.onDestroy();
    }

    private void loadForeignWords() {
        if (!isTranslateToForeign) {
            foreignWordList.add(cfExamQuestionnaireCross.getWord().getWordString());
            return;
        }
        DbExecutorImp<List<WordCFExamCross>> executor = FactoryUtil.<List<WordCFExamCross>>createDbExecutor();
        executor.execute_(new DbExecutor<List<WordCFExamCross>>() {
            @Override
            public List<WordCFExamCross> doInBackground() {
                return FactoryUtil.createTranslationWordRelationService(getApplication()).translateFromNativeCFExamCross(
                        cfExamQuestionnaireCross.getWord().getWordID(),
                        cfExamQuestionnaireCross.getCfExamQuestionnaire().getTargetTranslationLanguageID());
            }

            @Override
            public void onPostExecute(List<WordCFExamCross> item) {
                if (item == null) {
                    return;
                }
                List<String> words = new ArrayList<>();
                for (WordCFExamCross cross : item) {
                    words.add(cross.getWord().getWordString());
                }
                foreignWordList = words;
                if (words.size() > 1) {
                    ((Button) findViewById(R.id.btn_examPronounce)).setText("Pronounce (" + words.size() + ")");
                }
            }
        });
    }

    private void getHelpSentence() {
        if (isTranslateToForeign) {
// textToSpeechUtil.speak("test","test");

            Long nativeWordId = cfExamQuestionnaireCross.getWord().getWordID();
            Long toLanguageId = cfExamQuestionnaireCross.getLanguage().getLanguageID();
            Long fromLanguageId = cfExamQuestionnaireCross.getWord().getLanguageID();
            DbExecutorImp<List<HelpSentence>> dbExecutor = FactoryUtil.<List<HelpSentence>>createDbExecutor();
            dbExecutor.execute_(new DbExecutor<List<HelpSentence>>() {
                @Override
                public List<HelpSentence> doInBackground() {
                    return cfExamQuestionnaireService.findHelpSentenceByNativeQuestionWord(nativeWordId, toLanguageId, fromLanguageId);
                }

                @Override
                public void onPostExecute(List<HelpSentence> item) {
                    if (item.size() > 0) {

                        if (textToSpeechUtil != null) {

                            helpSentenceList = item;
                            final Button button = findViewById(R.id.btn_examHelpSound);
                            defaultHelpButtonText=button.getText().toString();
                            button.setText("("+ item.size()+") " +defaultHelpButtonText);
                        }
                    }

                }
            });


        }
    }

    private void checkIsTranslateToForeign() {
        DbExecutorImp<Boolean> dbExecutor = FactoryUtil.<Boolean>createDbExecutor();
        dbExecutor.execute_(new DbExecutor<Boolean>() {
            @Override
            public Boolean doInBackground() {

                try {
                    return translationService.isToForeignTranslation(
                            Session.getLongAttribute(getApplicationContext(), SessionNameAttribute.ProfileID, -1L),
                            cfExamQuestionnaireCross.getWord().getLanguageID(),
                            cfExamQuestionnaireCross.getCfExamQuestionnaire().getTargetTranslationLanguageID()
                    );
                } catch (Exception ex) {
                    return null;
                }


            }

            @Override
            public void onPostExecute(Boolean item) {

                if (item!=null) {
                    isTranslateToForeign=item;
                    findTranslationAndLanguage();
                    getHelpSentence();
                    loadForeignWords();


                } else {
                    Toast.makeText(getApplicationContext(), "Can not find Translation", Toast.LENGTH_SHORT).show();
                }

            }
        });

    }
}
