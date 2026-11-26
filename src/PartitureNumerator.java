import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class PartitureNumerator {



    // Donde has copiado el paquete de Windows
    private static final String PAQUETE = "C:\\enc2mp3-win";
    // La carpeta con las marchas (cada una con sus X.enc y X.pdf)
    // private static final String REPERTORIO = "D:\\1. REPERTORIO ACTUAL";

    /** 1) Numera to do el repertorio. */
    public static int numerarTodo(String ruta) throws Exception {
        return lanzar(List.of(ruta));
    }

    /** 2) Numera solo una marcha, p.ej. numerarMarcha("NAZARENO"). */
    public static int numerarMarcha(String ruta,String marcha) throws Exception {
        return lanzar(List.of(ruta, "--marcha", marcha));
    }

    /** 3) Numera solo una voz en todas las marchas, p.ej. numerarVoz("2TROMPETA"). */
    public static int numerarVoz(String ruta, String voz) throws Exception {
        return lanzar(List.of(ruta, "--papel", voz));
    }

    /** Lanza numerar_repertorio.py, escribe su salida y devuelve el codigo (0 = ha terminado). */
    private static int lanzar(List<String> argumentos) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(PAQUETE + "\\python\\python.exe");
        cmd.add(PAQUETE + "\\numerar_repertorio.py");
        cmd.addAll(argumentos);

        // OPCIONES
        // "--pistones", "fila"
        // "--pistones", "columna"
        // por defecto hace por fila pero si las notas no caben bien pone columna

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(new File(PAQUETE));
        pb.environment().put("PYTHONIOENCODING", "utf-8");
        pb.redirectErrorStream(true);
        Process p = pb.start();

        // Hay que leer la salida mientras trabaja; si no, el proceso se puede quedar bloqueado
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = r.readLine()) != null) {
                System.out.println(linea);
            }
        }
        return p.waitFor();
    }

    /*public static void main(String[] args) throws Exception {
        int codigo = numerarTodo();
        // int codigo = numerarMarcha("NAZARENO");
        // int codigo = numerarVoz("2TROMPETA");

        System.out.println(codigo == 0 ? "Terminado" : "Ha fallado (codigo " + codigo + ")");
        System.out.println("Informe: " + REPERTORIO + "\\numerar-informe.txt");
    }*/
}
