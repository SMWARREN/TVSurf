package app.tvsurf.browser;
class SiteInfoTest{
    public static void main(String[] args)throws Exception{
        String h="<title>Video 2 &amp; 3</title><meta property='og:site_name' content='Network'><link rel='apple-touch-icon' href='/mark.png'><meta property='og:image' content='https://cdn.example/social.jpg'><link rel='icon' href='http://bad.example/pic.png'>";
        SiteInfo root=SiteInfo.parse("https://sample.example/",h);
        assert root.name.equals("Network");
        assert root.images.iterator().next().equals("https://cdn.example/social.jpg");
        assert root.images.contains("https://sample.example/mark.png");
        assert root.images.size()==3;
        assert SiteInfo.parse("https://sample.example/page",h).name.equals("Video 2 & 3");
        assert SiteInfo.parse("https://sample.example/","<title>Sample — Website</title>").name.equals("Sample");
        assert SiteInfo.parse("https://sample.example/","").name.equals("sample.example");
        for(String url:args){SiteInfo info=SiteInfo.fetch(url);System.out.println(info.name+" "+info.images);}
    }
}
