package org.me.gcu.mccolgan_kevin_s2031889;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;
// adapter for the currency list
public class CurrencyStrength extends ArrayAdapter<Currency>
{
    private final LayoutInflater inflater;

    public CurrencyStrength(Context context, ArrayList<Currency> data)
    {

        super(context, 0, data);
        inflater = LayoutInflater.from(context);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent)
    {
        if (convertView == null)
        {
            convertView = inflater.inflate(R.layout.currency_row, parent, false);
        }

        Currency c = getItem(position);

        TextView txtCodeRate = convertView.findViewById(R.id.txtCodeRate);
        TextView txtTitle = convertView.findViewById(R.id.txtTitle);
        ImageView imgFlag = convertView.findViewById(R.id.imgFlag);

        if (c != null)
        {
            String code = (c.getCode() == null) ? "" : c.getCode();
            double rate = c.getRate();

            // first line: CODE : rate
            StringBuilder firstLine = new StringBuilder();
            if (!code.isEmpty())
            {
                firstLine.append(code);
            }
            if (rate != 0.0)
            {
                if (firstLine.length() > 0)
                {
                    firstLine.append(" : ");
                }
                firstLine.append(String.format(Locale.UK, "%.4f", rate));
            }
            txtCodeRate.setText(firstLine.toString());

            // second line
            String title = (c.getTitle() == null) ? "" : c.getTitle();
            txtTitle.setText(title);

            // background colour based on rate
            int colorResId;
            if (rate < 1.0)
            {
                colorResId = R.color.very_weak;
            }
            else if (rate < 5.0)
            {
                colorResId = R.color.weak;
            }
            else if (rate < 10.0)
            {
                colorResId = R.color.strong;
            }
            else
            {
                colorResId = R.color.very_strong;
            }

            int bgColor = ContextCompat.getColor(getContext(), colorResId);
            convertView.setBackgroundColor(bgColor);

            // set flag image
            int flagResId = CurrencyStrength.getFlagResourceForCode(getContext(), code);
            if (flagResId != 0)
            {
                imgFlag.setImageResource(flagResId);
                imgFlag.setVisibility(View.VISIBLE);
            }
            else
            {
                imgFlag.setVisibility(View.INVISIBLE);
            }
        }

        return convertView;
    }

    // helper Activity can reuse flag lookup
    public static int getFlagResourceForCode(Context context, String code)
    {
        if (code == null)
        {
            return 0;
        }

        code = code.toUpperCase(Locale.UK);

        // matches from drawable
        switch (code)
        {
            case "GBP": return getDrawableIdByName(context, "gb");
            case "EUR": return getDrawableIdByName(context, "eu");
            case "USD": return getDrawableIdByName(context, "us");
            case "JPY": return getDrawableIdByName(context, "jp");
            case "AUD": return getDrawableIdByName(context, "au");
            case "CAD": return getDrawableIdByName(context, "ca");
            case "CHF": return getDrawableIdByName(context, "ch");
            case "CNY": return getDrawableIdByName(context, "cn");
            case "NZD": return getDrawableIdByName(context, "nz");
            case "SEK": return getDrawableIdByName(context, "se");
            case "NOK": return getDrawableIdByName(context, "no");
            case "DKK": return getDrawableIdByName(context, "dk");
            case "INR": return getDrawableIdByName(context, "in");
            case "ZAR": return getDrawableIdByName(context, "za");
        }

        // use first 2 letters instread
        if (code.length() >= 2)
        {
            String guess = code.substring(0, 2).toLowerCase(Locale.UK);
            int guessedId = getDrawableIdByName(context, guess);
            if (guessedId != 0)
            {
                return guessedId;
            }
        }

        return 0;
    }

    // look up a drawable by its name
    private static int getDrawableIdByName(Context context, String name)
    {
        if (name == null) return 0;

        return context.getResources().getIdentifier(
                name.toLowerCase(Locale.UK),
                "drawable",
                context.getPackageName()
        );
    }
}
