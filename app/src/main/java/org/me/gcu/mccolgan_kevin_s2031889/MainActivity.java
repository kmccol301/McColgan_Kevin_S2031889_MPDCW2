package org.me.gcu.mccolgan_kevin_s2031889;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    // constants
    private static final String TAG = "RSS";
    private static final String URL_SOURCE = "https://www.fx-exchange.com/gbp/rss.xml";
    private static final long REFRESH_INTERVAL_MS = 60 * 1000L;

    // UI
    private Button startButton;
    private ListView listView;
    private TextView txtLastUpdated;

    // main currency boxes
    private LinearLayout boxUSD, boxEUR, boxJPY;
    private ImageView imgUSD, imgEUR, imgJPY;
    private TextView txtUSD, txtEUR, txtJPY;

    // search UI
    private EditText edtSearch;
    private Button btnSearch;

    // progress
    private ProgressBar progressBar;

    // data
    private String rssLastBuildDate = "";
    private ArrayList<Currency> items;
    private ArrayList<Currency> filteredItems;
    private CurrencyStrength adapter;

    // main currencies
    private Currency usdCurrency;
    private Currency eurCurrency;
    private Currency jpyCurrency;

    // threading
    private Handler mainHandler;
    private Handler refreshHandler;
    private Runnable refreshRunnable;
    private boolean isFetching = false;

    // auto refresh
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        linkUI();
        setupListView();
        setupHandlers();
        startAutoRefresh();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (refreshHandler != null && refreshRunnable != null) {
            refreshHandler.removeCallbacks(refreshRunnable);
        }
    }

    // link views and set listeners
    private void linkUI() {
        startButton = findViewById(R.id.startButton);
        txtLastUpdated = findViewById(R.id.txtLastUpdated);
        listView = findViewById(R.id.listViewItems);
        startButton.setOnClickListener(this);

        boxUSD = findViewById(R.id.boxUSD);
        boxEUR = findViewById(R.id.boxEUR);
        boxJPY = findViewById(R.id.boxJPY);

        imgUSD = findViewById(R.id.imgUSD);
        imgEUR = findViewById(R.id.imgEUR);
        imgJPY = findViewById(R.id.imgJPY);

        txtUSD = findViewById(R.id.txtUSD);
        txtEUR = findViewById(R.id.txtEUR);
        txtJPY = findViewById(R.id.txtJPY);

        boxUSD.setOnClickListener(this);
        boxEUR.setOnClickListener(this);
        boxJPY.setOnClickListener(this);
        txtUSD.setOnClickListener(this);
        txtEUR.setOnClickListener(this);
        txtJPY.setOnClickListener(this);

        edtSearch = findViewById(R.id.edtSearch);
        btnSearch = findViewById(R.id.btnSearch);
        btnSearch.setOnClickListener(this);

        progressBar = findViewById(R.id.progressBar);
        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }

        items = new ArrayList<>();
        filteredItems = new ArrayList<>();
    }

    private void setupListView() {
        adapter = new CurrencyStrength(this, filteredItems);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Currency clicked = adapter.getItem(position);
            showConverterDialog(clicked);
        });
    }

    // handlers for UI
    private void setupHandlers() {
        mainHandler = new Handler(Looper.getMainLooper());
        refreshHandler = new Handler(Looper.getMainLooper());
    }

    // button and panel clicks
    @Override
    public void onClick(View view) {
        int id = view.getId();

        if (id == R.id.startButton) {
            fetchData();
        } else if (id == R.id.btnSearch) {
            doSearch();
        } else if (id == R.id.boxUSD || id == R.id.txtUSD) {
            showMainCurrencyConverter(usdCurrency, "USD");
        } else if (id == R.id.boxEUR || id == R.id.txtEUR) {
            showMainCurrencyConverter(eurCurrency, "EUR");
        } else if (id == R.id.boxJPY || id == R.id.txtJPY) {
            showMainCurrencyConverter(jpyCurrency, "JPY");
        }
    }

    // start auto-refresh
    private void startAutoRefresh() {
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                fetchData();
                refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
            }
        };

        refreshHandler.post(refreshRunnable);
    }

    // run network and parsing on bacground thread
    private void fetchData() {
        // avoid overlapping calls
        if (isFetching) {
            return;
        }

        isFetching = true;
        showProgress(true);

        Thread thread = new Thread(() -> {
            String xml = downloadRSS(URL_SOURCE);
            ArrayList<Currency> parsed = parseRSS(xml);

            mainHandler.post(() -> {
                if (parsed == null || parsed.isEmpty()) {
                    if (items.isEmpty()) {
                        Toast.makeText(MainActivity.this,
                                "No data retrieved.",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this,
                                "Could not update data. Displaying previous data",
                                Toast.LENGTH_SHORT).show();
                    }

                    showProgress(false);
                    isFetching = false;
                    return;
                }

                items.clear();
                items.addAll(parsed);

                filteredItems.clear();
                filteredItems.addAll(parsed);

                adapter.notifyDataSetChanged();
                updateMainCurrenciesPanel();
                updateLastUpdatedLabel();

                showProgress(false);
                isFetching = false;
            });
        });

        thread.start();
    }

    // download XML as a string
    private String downloadRSS(String urlStr) {
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            URLConnection conn = url.openConnection();

            reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            String result = sb.toString();

            // trim to XML if wrapped
            int start = result.indexOf("<?");
            int end = result.indexOf("</rss>");
            if (start != -1 && end != -1) {
                result = result.substring(start, end + 6);
            }

            return result;
        } catch (Exception e) {
            Log.e(TAG, "Download error", e);
            return "";
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException ignored) {
            }
        }
    }

    // parsing into objects
    private ArrayList<Currency> parseRSS(String xml) {
        ArrayList<Currency> list = new ArrayList<>();

        if (xml == null || xml.isEmpty()) {
            return list;
        }

        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(true);
            XmlPullParser xpp = factory.newPullParser();
            xpp.setInput(new StringReader(xml));

            Currency currentItem = null;
            boolean insideItem = false;
            int eventType = xpp.getEventType();

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    String tagName = xpp.getName();

                    if (tagName.equalsIgnoreCase("item")) {
                        insideItem = true;
                        currentItem = new Currency();
                    } else if (!insideItem && tagName.equalsIgnoreCase("lastBuildDate")) {
                        rssLastBuildDate = xpp.nextText();
                    } else if (insideItem && currentItem != null) {
                        String tag = tagName.toLowerCase(Locale.UK);

                        if (tag.equals("title")) {
                            currentItem.setTitle(xpp.nextText());
                        } else if (tag.equals("link")) {
                            currentItem.setLink(xpp.nextText());
                        } else if (tag.equals("guid")) {
                            currentItem.setGuid(xpp.nextText());
                        } else if (tag.equals("pubdate")) {
                            currentItem.setPubDate(xpp.nextText());
                        } else if (tag.equals("description")) {
                            currentItem.setDescription(xpp.nextText());
                        } else if (tag.equals("category")) {
                            currentItem.setCategory(xpp.nextText());
                        }
                    }
                } else if (eventType == XmlPullParser.END_TAG) {
                    if (xpp.getName().equalsIgnoreCase("item") && currentItem != null) {
                        deriveCodeAndRateFromTitle(currentItem);
                        list.add(currentItem);
                        insideItem = false;
                    }
                }

                eventType = xpp.next();
            }

        } catch (Exception e) {
            Log.e(TAG, "Parsing error", e);
        }

        return list;
    }

    // extract code/rate from title/description
    private void deriveCodeAndRateFromTitle(Currency item) {
        String title = item.getTitle();
        if (title != null) {
            int open = title.lastIndexOf('(');
            int close = title.lastIndexOf(')');

            if (open != -1 && close != -1 && close > open) {
                String code = title.substring(open + 1, close).trim();
                if (code.length() == 3) {
                    item.setCode(code);
                }
            }
        }

        String desc = item.getDescription();
        if (desc != null) {
            int eqIndex = desc.indexOf('=');
            if (eqIndex != -1) {
                try {
                    String afterEq = desc.substring(eqIndex + 1).trim();
                    String[] parts = afterEq.split("\\s+");
                    double rate = Double.parseDouble(parts[0]);
                    item.setRate(rate);
                } catch (Exception ignored) {
                }
            }
        }
    }

    // update main currency boxes for USD/EUR/JPY
    private void updateMainCurrenciesPanel() {
        usdCurrency = eurCurrency = jpyCurrency = null;

        for (Currency c : items) {
            if (c.getCode() == null) {
                continue;
            }

            switch (c.getCode().toUpperCase(Locale.UK)) {
                case "USD":
                    usdCurrency = c;
                    break;
                case "EUR":
                    eurCurrency = c;
                    break;
                case "JPY":
                    jpyCurrency = c;
                    break;
            }
        }

        applyMainCurrencyBox(usdCurrency, txtUSD, imgUSD, boxUSD);
        applyMainCurrencyBox(eurCurrency, txtEUR, imgEUR, boxEUR);
        applyMainCurrencyBox(jpyCurrency, txtJPY, imgJPY, boxJPY);
    }

    // fill main box
    private void applyMainCurrencyBox(Currency c, TextView txt, ImageView img, LinearLayout box) {
        if (c == null) {
            box.setBackgroundColor(ContextCompat.getColor(this, R.color.weak));
            img.setVisibility(View.INVISIBLE);
            return;
        }

        txt.setText("1 GBP = " + c.getRate() + " " + c.getCode());

        int flagRes = CurrencyStrength.getFlagResourceForCode(this, c.getCode());
        if (flagRes != 0) {
            img.setImageResource(flagRes);
            img.setVisibility(View.VISIBLE);
        } else {
            img.setVisibility(View.INVISIBLE);
        }

        double rate = c.getRate();
        int colorResId;

        if (rate < 1.0)
            colorResId = R.color.very_weak;
        else if (rate < 5.0)
            colorResId = R.color.weak;
        else if (rate < 10.0)
            colorResId = R.color.strong;
        else
            colorResId = R.color.very_strong;

        box.setBackgroundColor(ContextCompat.getColor(this, colorResId));
    }

    // last updated label
    private void updateLastUpdatedLabel() {
        if (txtLastUpdated == null) {
            return;
        }

        if (rssLastBuildDate == null || rssLastBuildDate.isEmpty()) {
            txtLastUpdated.setText("Last updated: unknown");
        } else {
            txtLastUpdated.setText("Last updated: " + rssLastBuildDate);
        }
    }

    private void showProgress(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }

        if (startButton != null) {
            startButton.setEnabled(!show);
        }
    }

    // search by code, name, description
    private void doSearch() {
        if (items.isEmpty()) {
            Toast.makeText(this, "No data", Toast.LENGTH_SHORT).show();
            return;
        }

        String query = edtSearch.getText().toString().toLowerCase(Locale.UK);

        filteredItems.clear();

        if (query.isEmpty()) {
            filteredItems.addAll(items);
        } else {
            for (Currency c : items) {
                String code = (c.getCode() == null) ? "" : c.getCode().toLowerCase(Locale.UK);
                String title = (c.getTitle() == null) ? "" : c.getTitle().toLowerCase(Locale.UK);
                String desc = (c.getDescription() == null) ? "" : c.getDescription().toLowerCase(Locale.UK);

                if (code.contains(query) || title.contains(query) || desc.contains(query)) {
                    filteredItems.add(c);
                }
            }
        }

        adapter.notifyDataSetChanged();
        updateMainCurrenciesPanel();
    }

    // converter dialog for a given currency
    private void showConverterDialog(final Currency c) {
        if (c == null) {
            new AlertDialog.Builder(this)
                    .setTitle("Converter")
                    .setMessage("No data available.")
                    .setPositiveButton("Ok", null)
                    .show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.converter, null);
        builder.setView(dialogView);

        builder.setTitle("Convert GBP ↔ " + c.getCode());

        final TextView txtRateInfo = dialogView.findViewById(R.id.txtRateInfo);
        final TextView txtDirection = dialogView.findViewById(R.id.txtDirection);
        final EditText edtAmount = dialogView.findViewById(R.id.edtAmount);
        final TextView txtResult = dialogView.findViewById(R.id.txtResult);
        Button btnSwap = dialogView.findViewById(R.id.btnSwap);
        Button btnConvert = dialogView.findViewById(R.id.btnConvert);

        txtRateInfo.setText("1 GBP = " + c.getRate() + " " + c.getCode());

        final boolean[] gbpToOther = {true};

        Runnable updateDirection = () -> {
            if (gbpToOther[0])
                txtDirection.setText("Convert: GBP → " + c.getCode());
            else
                txtDirection.setText("Convert: " + c.getCode() + " → GBP");
        };
        updateDirection.run();

        btnSwap.setOnClickListener(v -> {
            gbpToOther[0] = !gbpToOther[0];
            edtAmount.setText("");
            txtResult.setText("");
            updateDirection.run();
        });

        btnConvert.setOnClickListener(v -> {
            String amountStr = edtAmount.getText().toString().trim();

            if (amountStr.isEmpty()) {
                edtAmount.setError("Enter amount");
                return;
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr);
            } catch (Exception e) {
                edtAmount.setError("Invalid input");
                return;
            }

            if (amount < 0) {
                edtAmount.setError("Amount cannot be negative");
                return;
            }

            double resultValue = (gbpToOther[0])
                    ? amount * c.getRate()
                    : amount / c.getRate();

            String codeOut = (gbpToOther[0]) ? c.getCode() : "GBP";
            String formatted = String.format(Locale.UK, "%.2f", resultValue);

            txtResult.setText("Result: " + formatted + " " + codeOut);
        });

        builder.setPositiveButton("Close", null);
        builder.show();
    }

    // helper
    private void showMainCurrencyConverter(Currency c, String code) {
        if (c == null) {
            new AlertDialog.Builder(this)
                    .setTitle(code)
                    .setMessage("Data loading…")
                    .setPositiveButton("Ok", null)
                    .show();
        } else {
            showConverterDialog(c);
        }
    }
}
