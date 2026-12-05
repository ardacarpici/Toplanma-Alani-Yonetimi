package tr.edu.dogus.toplanma.servis;

import tr.edu.dogus.toplanma.model.OlayKaydi;

// Yeni bir olay (uyarı, yönlendirme, eşleşme...) oluştuğunda haberdar olmak isteyen sınıflar bunu uygular.
// Arayüz bu sayede servis sınıfına bağımlı olmadan bildirimleri anında ekranda gösterebiliyor.
public interface OlayDinleyici {

    void olayOlustu(OlayKaydi olay);
}
