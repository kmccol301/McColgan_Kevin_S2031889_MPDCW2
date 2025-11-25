package org.me.gcu.mccolgan_kevin_s2031889;

public class Currency {

    // fields for parsing
    private String title;
    private String link;
    private String guid;
    private String pubDate;
    private String description;
    private String category;

    // fields utilised in app
    private String code;
    private double rate;

    public Currency() { }

    // Code and Rate
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public double getRate() { return rate; }
    public void setRate(double rate) { this.rate = rate; }

    // RSS data for parsing
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public String getGuid() { return guid; }
    public void setGuid(String guid) { this.guid = guid; }

    public String getPubDate() { return pubDate; }
    public void setPubDate(String pubDate) { this.pubDate = pubDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
