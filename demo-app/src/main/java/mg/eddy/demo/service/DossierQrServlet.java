package mg.eddy.demo.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import mg.eddy.demo.model.Account;
import mg.eddy.demo.model.Patient;

public class DossierQrServlet extends HttpServlet {

    @Override
    protected void doGet(
        HttpServletRequest request,
        HttpServletResponse response
    ) throws IOException {
        Account account = (Account) request.getSession().getAttribute("account");
        String id = request.getParameter("id");
        Patient patient = account.isDoctor()
            ? AppData.PATIENTS.findForDoctor(id, account.getProfileId())
            : AppData.PATIENTS.findForAccount(account);
        if (patient == null || !patient.getId().equals(id)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String dossierUrl = DossierLink.forPatient(
            request,
            AppData.PATIENTS.qrTokenForPatient(patient.getId())
        );
        try {
            response.setContentType("image/png");
            ImageIO.write(imageForUrl(dossierUrl), "PNG", response.getOutputStream());
        } catch (WriterException e) {
            throw new IOException("Création du QR code impossible", e);
        }
    }

    public static BufferedImage imageForUrl(String dossierUrl) throws WriterException {
        BitMatrix matrix = new QRCodeWriter().encode(dossierUrl, BarcodeFormat.QR_CODE, 240, 240);
        BufferedImage image = new BufferedImage(
            matrix.getWidth(),
            matrix.getHeight(),
            BufferedImage.TYPE_INT_RGB
        );
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                image.setRGB(x, y, matrix.get(x, y) ? 0x173b35 : 0xffffff);
            }
        }
        return image;
    }
}
