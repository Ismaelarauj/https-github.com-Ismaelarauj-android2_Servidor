package com.example.mensagensdodia.ui;

import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.example.mensagensdodia.R;
import com.example.mensagensdodia.model.MensagemContract;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ListaMensagensFragment extends Fragment {

    private static final String TAG = "ListaMensagensFragment";
    private ListView listView;
    private ImageButton nextPageButton;
    private int currentPage = 0;
    private static final int PAGE_SIZE = 10;
    private ExecutorService executorService;
    private Handler mainHandler;
    private SimpleCursorAdapter adapter;
    private Cursor currentCursor;
    private boolean isLoading = false;
    private SparseBooleanArray expandedItems; // Para rastrear itens expandidos

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
        expandedItems = new SparseBooleanArray(); // Inicializar SparseBooleanArray
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        try {
            Log.d(TAG, "Iniciando onCreateView");
            View view = inflater.inflate(R.layout.fragment_lista_mensagens, container, false);
            Log.d(TAG, "Layout fragment_lista_mensagens inflado com sucesso");

            listView = view.findViewById(R.id.list_mensagens);
            nextPageButton = view.findViewById(R.id.next_page_button);

            // Configurar listener para o botão de adicionar
            FloatingActionButton btnAdd = view.findViewById(R.id.btn_add_mensagem);
            btnAdd.setOnClickListener(v -> {
                Log.d(TAG, "Botão de adicionar clicado");
                Animation scaleAnim = AnimationUtils.loadAnimation(getContext(), R.anim.scale_button);
                v.startAnimation(scaleAnim);
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new CadastroMensagemFragment());
                transaction.addToBackStack(null);
                transaction.commit();
                Log.d(TAG, "Navegação para CadastroMensagemFragment iniciada");
            });

            // Configurar botão de próxima página
            nextPageButton.setOnClickListener(v -> {
                Log.d(TAG, "Botão de próxima página clicado");
                currentPage++;
                loadMensagens();
            });

            // Inicializar o adaptador
            adapter = new SimpleCursorAdapter(
                    getContext(),
                    R.layout.list_item_mensagem,
                    null,
                    new String[]{MensagemContract.MensagemEntry.COLUMN_MENSAGEM, MensagemContract.MensagemEntry.COLUMN_AUTOR},
                    new int[]{android.R.id.text1, android.R.id.text2},
                    0
            ) {
                @Override
                public void bindView(View view, android.content.Context context, Cursor cursor) {
                    super.bindView(view, context, cursor);
                    TextView summary = view.findViewById(android.R.id.text1);
                    TextView autor = view.findViewById(android.R.id.text2);
                    TextView fullMessage = view.findViewById(R.id.full_message);
                    LinearLayout actionButtons = view.findViewById(R.id.action_buttons);
                    ImageButton btnEdit = view.findViewById(R.id.btn_edit);
                    ImageButton btnDelete = view.findViewById(R.id.btn_delete);

                    int mensagemIndex = cursor.getColumnIndex(MensagemContract.MensagemEntry.COLUMN_MENSAGEM);
                    int autorIndex = cursor.getColumnIndex(MensagemContract.MensagemEntry.COLUMN_AUTOR);
                    int idIndex = cursor.getColumnIndex(MensagemContract.MensagemEntry._ID);

                    if (mensagemIndex >= 0 && autorIndex >= 0 && idIndex >= 0) {
                        String mensagem = cursor.getString(mensagemIndex);
                        String autorText = cursor.getString(autorIndex);
                        long id = cursor.getLong(idIndex);

                        summary.setText(mensagem);
                        autor.setText(autorText);
                        fullMessage.setText(mensagem);
                        Log.d(TAG, "bindView: mensagem=" + mensagem + ", autor=" + autorText + ", id=" + id);

                        // Configurar visibilidade com base no estado expandido
                        boolean isExpanded = expandedItems.get((int) id, false);
                        summary.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
                        fullMessage.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
                        actionButtons.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
                        summary.setMaxLines(isExpanded ? Integer.MAX_VALUE : 2);

                        // Configurar botões de editar e excluir
                        btnEdit.setOnClickListener(v -> {
                            Log.d(TAG, "Botão de editar clicado para mensagem id=" + id);
                            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                            CadastroMensagemFragment fragment = new CadastroMensagemFragment();
                            Bundle args = new Bundle();
                            args.putLong("id", id);
                            args.putString("mensagem", mensagem);
                            args.putString("autor", autorText);
                            fragment.setArguments(args);
                            transaction.replace(R.id.fragment_container, fragment);
                            transaction.addToBackStack(null);
                            transaction.commit();
                            Log.d(TAG, "Navegação para CadastroMensagemFragment (editar) iniciada");
                        });

                        btnDelete.setOnClickListener(v -> {
                            Log.d(TAG, "Botão de excluir clicado para mensagem id=" + id);
                            Snackbar snackbar = Snackbar.make(
                                            view,
                                            "Deseja excluir esta mensagem?",
                                            Snackbar.LENGTH_LONG
                                    )
                                    .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                    .setTextColor(getResources().getColor(android.R.color.white))
                                    .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                    .setAction("Confirmar", actionView -> {
                                        executorService.execute(() -> {
                                            try {
                                                if (getActivity() != null && !getActivity().isFinishing()) {
                                                    Uri uri = ContentUris.withAppendedId(MensagemContract.MensagemEntry.CONTENT_URI, id);
                                                    int rowsDeleted = getActivity().getContentResolver().delete(uri, null, null);
                                                    mainHandler.post(() -> {
                                                        if (rowsDeleted > 0) {
                                                            Snackbar.make(
                                                                            view,
                                                                            "Mensagem excluída com sucesso",
                                                                            Snackbar.LENGTH_SHORT
                                                                    )
                                                                    .setBackgroundTint(getResources().getColor(android.R.color.holo_green_dark))
                                                                    .setTextColor(getResources().getColor(android.R.color.white))
                                                                    .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                                                    .show();
                                                            expandedItems.delete((int) id); // Remover estado expandido
                                                            loadMensagens(); // Atualizar lista
                                                        } else {
                                                            Snackbar.make(
                                                                            view,
                                                                            "Erro ao excluir mensagem",
                                                                            Snackbar.LENGTH_SHORT
                                                                    )
                                                                    .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                                                    .setTextColor(getResources().getColor(android.R.color.white))
                                                                    .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                                                    .show();
                                                        }
                                                    });
                                                }
                                            } catch (Exception e) {
                                                mainHandler.post(() -> {
                                                    Snackbar.make(
                                                                    view,
                                                                    "Erro ao excluir mensagem",
                                                                    Snackbar.LENGTH_SHORT
                                                            )
                                                            .setBackgroundTint(getResources().getColor(android.R.color.holo_red_dark))
                                                            .setTextColor(getResources().getColor(android.R.color.white))
                                                            .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                                                            .show();
                                                });
                                                Log.e(TAG, "Erro ao excluir mensagem: ", e);
                                            }
                                        });
                                    });
                            snackbar.show();
                        });
                    } else {
                        Log.e(TAG, "Colunas não encontradas: mensagemIndex=" + mensagemIndex + ", autorIndex=" + autorIndex + ", idIndex=" + idIndex);
                        summary.setText("Erro: Mensagem não disponível");
                        autor.setText("Erro: Autor não disponível");
                        fullMessage.setText("Erro: Mensagem não disponível");
                        actionButtons.setVisibility(View.GONE);
                    }
                }
            };
            listView.setAdapter(adapter);
            listView.setEmptyView(view.findViewById(R.id.empty_view));

            // Configurar clique nos itens da lista
            listView.setOnItemClickListener((parent, view1, position, id) -> {
                Log.d(TAG, "Item da lista clicado na posição: " + position + ", id: " + id);
                TextView fullMessage = view1.findViewById(R.id.full_message);
                TextView summary = view1.findViewById(android.R.id.text1);
                LinearLayout actionButtons = view1.findViewById(R.id.action_buttons);

                // Alternar estado expandido
                boolean isExpanded = expandedItems.get((int) id, false);
                expandedItems.put((int) id, !isExpanded);

                if (!isExpanded) {
                    // Expandir
                    fullMessage.setVisibility(View.VISIBLE);
                    summary.setVisibility(View.GONE);
                    actionButtons.setVisibility(View.VISIBLE);
                    Log.d(TAG, "Mensagem expandida para id: " + id);
                } else {
                    // Minimizar
                    fullMessage.setVisibility(View.GONE);
                    summary.setVisibility(View.VISIBLE);
                    actionButtons.setVisibility(View.GONE);
                    summary.setMaxLines(2);
                    Log.d(TAG, "Mensagem minimizada para id: " + id);
                }

                view1.requestLayout();
                view1.invalidate();
            });

            // Verificar altura da ListView após o layout
            listView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    Log.d(TAG, "ListView layout concluído. Altura: " + listView.getHeight() + ", Width: " + listView.getWidth());
                    // Não remover o listener para monitorar mudanças contínuas
                }
            });

            loadMensagens();
            return view;
        } catch (Exception e) {
            Log.e(TAG, "Erro ao inicializar ListaMensagensFragment: ", e);
            throw e;
        }
    }

    private void loadMensagens() {
        if (isLoading) {
            Log.d(TAG, "Consulta já em andamento, ignorando nova solicitação");
            return;
        }
        isLoading = true;
        Log.d(TAG, "Carregando mensagens, página: " + currentPage);
        executorService.execute(() -> {
            Cursor cursor = null;
            try {
                if (getActivity() != null && !getActivity().isFinishing()) {
                    String[] projection = {
                            MensagemContract.MensagemEntry._ID,
                            MensagemContract.MensagemEntry.COLUMN_MENSAGEM,
                            MensagemContract.MensagemEntry.COLUMN_AUTOR,
                            MensagemContract.MensagemEntry.COLUMN_FAVORITA
                    };
                    cursor = getActivity().getContentResolver().query(
                            MensagemContract.MensagemEntry.CONTENT_URI,
                            projection,
                            null,
                            null,
                            MensagemContract.MensagemEntry._ID + " LIMIT " + PAGE_SIZE + " OFFSET " + (currentPage * PAGE_SIZE));
                    Log.d(TAG, "Consulta ao ContentProvider concluída");
                    if (cursor != null && cursor.moveToFirst()) {
                        do {
                            int mensagemIndex = cursor.getColumnIndex(MensagemContract.MensagemEntry.COLUMN_MENSAGEM);
                            int autorIndex = cursor.getColumnIndex(MensagemContract.MensagemEntry.COLUMN_AUTOR);
                            if (mensagemIndex >= 0 && autorIndex >= 0) {
                                String mensagem = cursor.getString(mensagemIndex);
                                String autor = cursor.getString(autorIndex);
                                Log.d(TAG, "Item do Cursor: mensagem=" + mensagem + ", autor=" + autor);
                            } else {
                                Log.e(TAG, "Colunas não encontradas no Cursor: mensagemIndex=" + mensagemIndex + ", autorIndex=" + autorIndex);
                            }
                        } while (cursor.moveToNext());
                        cursor.moveToFirst();
                    } else {
                        Log.w(TAG, "Cursor nulo ou vazio");
                    }
                } else {
                    Log.w(TAG, "Atividade é nula ou finalizando, consulta não executada");
                }
                Cursor finalCursor = cursor;
                mainHandler.post(() -> updateUI(finalCursor));
            } catch (Exception e) {
                Log.e(TAG, "Erro ao consultar ContentProvider: ", e);
                mainHandler.post(() -> updateUI(null));
            }
        });
    }

    private void updateUI(Cursor cursor) {
        isLoading = false;
        TextView emptyView = getView() != null ? getView().findViewById(R.id.empty_view) : null;
        if (cursor == null || cursor.getCount() == 0) {
            Log.e(TAG, "Cursor retornado é nulo ou vazio");
            listView.setVisibility(View.GONE);
            if (emptyView != null) {
                emptyView.setVisibility(View.VISIBLE);
            }
            expandedItems.clear(); // Limpar estados expandidos
            return;
        }
        Log.d(TAG, "Cursor retornado com " + cursor.getCount() + " itens");
        Log.d(TAG, "Colunas no Cursor: " + String.join(", ", cursor.getColumnNames()));
        if (currentCursor != null && !currentCursor.isClosed()) {
            currentCursor.close();
        }
        currentCursor = cursor;
        listView.setVisibility(View.VISIBLE);
        if (emptyView != null) {
            emptyView.setVisibility(View.GONE);
        }
        adapter.swapCursor(cursor);
        listView.requestLayout();
        listView.invalidate();
        Log.d(TAG, "Adaptador atualizado com novo Cursor. ListView height: " + listView.getHeight() + ", Width: " + listView.getWidth());
        nextPageButton.setVisibility(cursor.getCount() >= PAGE_SIZE ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume chamado, reiniciando página");
        currentPage = 0;
        expandedItems.clear(); // Limpar estados expandidos ao reiniciar
        loadMensagens();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (currentCursor != null && !currentCursor.isClosed()) {
            currentCursor.close();
        }
        executorService.shutdownNow();
        Log.d(TAG, "ExecutorService finalizado");
    }
}