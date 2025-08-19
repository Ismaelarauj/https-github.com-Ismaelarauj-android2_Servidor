package com.example.mensagensdodia.ui;

import android.content.ContentUris;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import androidx.fragment.app.Fragment;
import com.example.mensagensdodia.R;
import com.example.mensagensdodia.model.MensagemContract;
import com.google.android.material.snackbar.Snackbar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CadastroMensagemFragment extends Fragment {
    private EditText etMensagem, etAutor;
    private Button btnSalvar;
    private ExecutorService executorService;
    private Handler mainHandler;
    private boolean isSaving = false;
    private long mensagemId = -1; // Para edição

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        // Verificar se é modo de edição
        if (getArguments() != null) {
            mensagemId = getArguments().getLong("id", -1);
            String mensagem = getArguments().getString("mensagem", "");
            String autor = getArguments().getString("autor", "");
            if (mensagemId != -1) {
                // Modo de edição
                Bundle bundle = new Bundle();
                bundle.putString("mensagem", mensagem);
                bundle.putString("autor", autor);
                setArguments(bundle);
            }
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_cadastro_mensagem, container, false);
        etMensagem = view.findViewById(R.id.et_mensagem);
        etAutor = view.findViewById(R.id.et_autor);
        btnSalvar = view.findViewById(R.id.btn_salvar);

        // Preencher campos se for modo de edição
        if (getArguments() != null && mensagemId != -1) {
            etMensagem.setText(getArguments().getString("mensagem", ""));
            etAutor.setText(getArguments().getString("autor", ""));
            btnSalvar.setText(R.string.atualizar);
        }

        btnSalvar.setOnClickListener(v -> {
            if (isSaving) {
                return; // Evitar cliques múltiplos
            }
            isSaving = true;
            btnSalvar.setEnabled(false);

            Animation scaleAnim = AnimationUtils.loadAnimation(getContext(), R.anim.scale_button);
            v.startAnimation(scaleAnim);

            String mensagem = etMensagem.getText().toString().trim();
            String autor = etAutor.getText().toString().trim();

            if (mensagem.isEmpty() || autor.isEmpty()) {
                Snackbar.make(
                                view,
                                getString(R.string.mensagem_hint),
                                Snackbar.LENGTH_LONG
                        )
                        .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                        .setTextColor(getResources().getColor(android.R.color.white))
                        .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                        .show();
                isSaving = false;
                btnSalvar.setEnabled(true);
                return;
            }

            ContentValues values = new ContentValues();
            values.put(MensagemContract.MensagemEntry.COLUMN_MENSAGEM, mensagem);
            values.put(MensagemContract.MensagemEntry.COLUMN_AUTOR, autor);
            values.put(MensagemContract.MensagemEntry.COLUMN_FAVORITA, 0);

            executorService.execute(() -> {
                try {
                    if (getActivity() != null && !getActivity().isFinishing()) {
                        if (mensagemId == -1) {
                            // Inserção
                            getActivity().getContentResolver().insert(MensagemContract.MensagemEntry.CONTENT_URI, values);
                            mainHandler.post(() -> {
                                Snackbar.make(
                                                view,
                                                getString(R.string.success_message),
                                                Snackbar.LENGTH_LONG
                                        )
                                        .setBackgroundTint(getResources().getColor(android.R.color.holo_green_dark))
                                        .setTextColor(getResources().getColor(android.R.color.white))
                                        .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                        .show();
                                etMensagem.setText("");
                                etAutor.setText("");
                                getParentFragmentManager().popBackStack();
                                isSaving = false;
                                btnSalvar.setEnabled(true);
                            });
                        } else {
                            // Atualização
                            Uri uri = ContentUris.withAppendedId(MensagemContract.MensagemEntry.CONTENT_URI, mensagemId);
                            int rowsUpdated = getActivity().getContentResolver().update(uri, values, null, null);
                            mainHandler.post(() -> {
                                if (rowsUpdated > 0) {
                                    Snackbar.make(
                                                    view,
                                                    "Mensagem atualizada com sucesso",
                                                    Snackbar.LENGTH_LONG
                                            )
                                            .setBackgroundTint(getResources().getColor(android.R.color.holo_green_dark))
                                            .setTextColor(getResources().getColor(android.R.color.white))
                                            .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                            .show();
                                    getParentFragmentManager().popBackStack();
                                } else {
                                    Snackbar.make(
                                                    view,
                                                    getString(R.string.error_message),
                                                    Snackbar.LENGTH_LONG
                                            )
                                            .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                            .setTextColor(getResources().getColor(android.R.color.white))
                                            .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                            .show();
                                }
                                isSaving = false;
                                btnSalvar.setEnabled(true);
                            });
                        }
                    } else {
                        mainHandler.post(() -> {
                            Snackbar.make(
                                            view,
                                            getString(R.string.error_message),
                                            Snackbar.LENGTH_LONG
                                    )
                                    .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                    .setTextColor(getResources().getColor(android.R.color.white))
                                    .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                    .show();
                            isSaving = false;
                            btnSalvar.setEnabled(true);
                        });
                    }
                } catch (Exception e) {
                    mainHandler.post(() -> {
                        Snackbar.make(
                                        view,
                                        getString(R.string.error_message),
                                        Snackbar.LENGTH_LONG
                                )
                                .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                .setTextColor(getResources().getColor(android.R.color.white))
                                .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                .show();
                        isSaving = false;
                        btnSalvar.setEnabled(true);
                    });
                    e.printStackTrace();
                }
            });
        });

        return view;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executorService.shutdownNow();
    }
}