import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    private static final String K2PDFOPT_EXE = "C:\\Users\\eduar\\Downloads\\k2pdfopt.exe";

    private static final List<OriginFolder> ORIGINS_FOLDER = List.of(
            new OriginFolder("C:\\Users\\eduar\\Desktop\\Temporal\\1. REPERTORIO ACTUAL", "LENTO"),
            new OriginFolder("C:\\Users\\eduar\\Desktop\\Temporal\\1. REPERTORIO ACTUAL (ORDINARIO)", "ORDINARIO"),
            new OriginFolder("C:\\Users\\eduar\\Desktop\\Temporal\\1. REPERTORIO ACTUAL (NAVIDAD)", "NAVIDAD"),
            new OriginFolder("C:\\Users\\eduar\\Desktop\\Temporal\\12. EJERCICIOS PRIMERAS CORNETAS", "EJERCICIOS")
    );
    private static final String DESTINATION_FOLDER = "C:\\Users\\eduar\\Desktop\\Temporal\\6. PARTITURAS POR VOCES";
    private static final String DESTINATION_FOLDER_ENCORE = "C:\\Users\\eduar\\Desktop\\Temporal\\6. PARTITURAS POR VOCES ENCORE";

    private static final List<String> EXTENSIONS = List.of(".pdf", ".xml", ".enc");

    private static final  Boolean ONLY_CROP = false;

    // las partituras con esto en el nombre ya vienen hechas: no se numeran ni se recortan,
    // y se recolocan al final, en el mismo sitio que su partitura normal
    private static final String GENERADO = "(GENERADO)";

    // directorios a extraer
    private static final List<String> DIRS_TO_CROP = List.of(
            "ALL_DIRS"//, // si tiene esto se incluiran all directories
            //"1CORNETA(APOYO)"
    );

    // marchas a recortar
    private static final List<String> MARCHS_TO_CROP = List.of(
           //"ALL_MARCHS" // si tiene esto se incluiran all marchs
           // "A JESUS EL NAZARENO",
           // "A TUS BRAZOS MADRE",
           // "AL COMPAS DE TU ANDAR DESPOJADO",
           // "AMOR DE MADRE",
           // "AVE MARIA",
           // "BENDICION",
           // "CLEMENCIA",
           // "CONSUELO",
           // "CONSUELO GITANO",
           // "COSTALERO DE LA FE",
           // "CRISTO DE LAS SIETE PALABRAS",
           // "CRISTO DEL AMOR",
           // "DE TU CONSUELO... NUESTRA FE",
           // "DEVOCION"
           //"JESUS ANTE ANAS"
           // "EL AMOR",
           // "EL CACHORRO",
           // "EL MILAGRO",
           // "EN EL CIELO DE TU GLORIA"
           // "MISERICORDIA ISLEÑA"
           // "AVE MARIA",
           // "EN EL CIELO DE TU GLORIA",
           // "PRENDIDO POR TU AMOR",
           // "STABAT MATER",
           // "ANGEL ETERNO",
           // "VIRGEN DE LA SALUD",
           // "EN TU BUENA MUERTE",
           // "SACRA EXPIRACION",
           // "EGO SUM",
            //"SILENCIO BLANCO",
           // "Y TU, ESTRELLA"
          //  "NOTAS LARGAS RESPIRACION",
          //  "FLEXIBILIDAD",
          //  "FLEXIBILIDAD2",
          //  "VARIOS",
          //  "VARIOS2",
          //  "PRECISION",
            // "PICADOS",
         //  "CONSUELO GITANO"
    );

    // conversion a mp3
    private static Boolean CONVERT_TO_MP3 = false;
    private static String BASE_DIR_ENC_TO_MP3 = "C:\\enc2mp3-win";
    private static String COLETILLA = " - (MP3)";
    // marchas a recortar
    private static final List<String> MARCHS_TO_CONVERT_TO_MP3 = List.of(
            "NUEVA"
            //"SACRA EXPIRACION",
            //"DEVOCION"
            //"Y TU, ESTRELLA"
            //  "NOTAS LARGAS RESPIRACION",
            //  "FLEXIBILIDAD",
            //  "FLEXIBILIDAD2",
            //  "VARIOS",
            //  "VARIOS2",
            //  "PRECISION",
            // "PICADOS",
            //  "CONSUELO GITANO"
    );

    public static void main(String[] args) throws IOException {

        if(ONLY_CROP.equals(Boolean.FALSE)) {

            // eliminamos y creamos el directorio de destino
            System.out.println("------------------------------------------");
            System.out.println("LIMPIAMOS LOS DIRECTORIOS");
            System.out.println("------------------------------------------");
            //deleteDirectory(DESTINATION_FOLDER);
            //createDirectory(DESTINATION_FOLDER);
            //deleteDirectory(DESTINATION_FOLDER_ENCORE);
            //createDirectory(DESTINATION_FOLDER_ENCORE);

            System.out.println("------------------------------------------");
            System.out.println("NUMERAMOS LAS PARTITURAS");
            System.out.println("------------------------------------------");
            // ahora antes de hacer nada, montamos las partituras numeradas
            // NOTA: las partituras (GENERADO) no se numeran. No hace falta filtrarlas aqui porque
            // numerar_repertorio.py solo numera los papeles que tienen su .enc analogo al .pdf,
            // y las generadas no tienen .enc, asi que el script las ignora solo.
            try {
                for (OriginFolder originFolder : ORIGINS_FOLDER) {
                    int result = PartitureNumerator.numerarTodo(originFolder.getFolder());
                    if (result != 0) {
                        System.out.println("Ha fallado (codigo " + result + ")");
                    }
                }
            } catch (Exception e) {
                System.out.println("FALLO AL NUMERAR LAS PARTITURAS: \n" + e);
            }

            System.out.println("------------------------------------------");
            System.out.println("REALIZAMOS LA EXTRACCION");
            System.out.println("------------------------------------------");
            // las (GENERADO) no se colocan ahora, sino al final, despues del recorte
            recolocarPartituras(false);
        }

        // 3. POST-PROCESADO: Una vez que todos los archivos están en sus carpetas de destino...
        System.out.println("------------------------------------------");
        System.out.println("RECORTE MASIVO DE PARTITURAS");
        System.out.println("------------------------------------------");

        aplicarRecorteMasivo(DESTINATION_FOLDER);

        if(ONLY_CROP.equals(Boolean.FALSE)) {

            // 4. POST-PROCESADO: Una vez que todos los archivos están en sus carpetas de destino...
            System.out.println("------------------------------------------");
            System.out.println("CONVERSION A MP3");
            System.out.println("------------------------------------------");
            convertirPartituras(DESTINATION_FOLDER_ENCORE, DESTINATION_FOLDER);

            // 5. por ultimo colocamos las (GENERADO), que ya vienen numeradas/recortadas
            System.out.println("------------------------------------------");
            System.out.println("COLOCAMOS LAS PARTITURAS GENERADAS");
            System.out.println("------------------------------------------");
            recolocarPartituras(true);
        }

        System.out.println(">>> [PROCESO FINALIZADO CON ÉXITO]");
    }

    /**
     * Copia cada partitura de origen a la carpeta de su voz.
     * Si soloGenerados es true solo coloca las (GENERADO); si es false, solo las que no lo son.
     */
    private static void recolocarPartituras(boolean soloGenerados) throws IOException {
        // recorremos los directorios de origen
        for (OriginFolder originFolder : ORIGINS_FOLDER) {

            // Cambia esta ruta al directorio que contiene las partituras en tu computadora
            Path partiturasDirectorio = Paths.get(originFolder.getFolder());

            // Usa un try-with-resources para cerrar automáticamente el stream de directorios
            try (Stream<Path> directoriosStream = Files.list(partiturasDirectorio)) {
                directoriosStream.filter(Files::isDirectory).forEach(subdirectorio -> {
                    String marchName = subdirectorio.getFileName().toString();

                    // Usa un try-with-resources para cerrar automáticamente el stream de archivos
                    try (Stream<Path> archivosStream = Files.list(subdirectorio)) {
                        archivosStream.filter(file -> Files.isRegularFile(file)
                                && getExtension(file.getFileName().toString()).isPresent()
                                && esGenerado(file.getFileName().toString()) == soloGenerados
                        ).forEach(archivo -> {
                            // Comprueba si el nombre del archivo coincide con el patrón deseado (1CORNETA, 2CORNETA, etc.)
                            String partituraName = archivo.getFileName().toString();
                            String extension = getExtension(partituraName).get();

                            for (FiltersVoice voice : Voices.VOICES) {
                                Optional<PartitureData> partitureData = getPartitureDataVoice(
                                        voice,
                                        marchName,
                                        partituraName,
                                        originFolder.getPrefix(),
                                        extension
                                );

                                if (partitureData.isPresent()) {
                                    // las generadas que ya vienen recortadas van a la carpeta de recortadas
                                    if (soloGenerados && partituraName.toUpperCase().contains("RECORTADA")) {
                                        partitureData.get().setFolder(getCarpetaRecortadas(partitureData.get().getFolder()));
                                    }
                                    copiarYRenombrarArchivo(archivo, partitureData.get());
                                }
                            }
                        });
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    /** Carpeta hermana donde van las recortadas: "X" -> "X - (RECORTADAS)", "X - (NUMEROS)" -> "X - (NUMEROS)(RECORTADAS)". */
    private static String getCarpetaRecortadas(String carpeta) {
        Path path = Paths.get(carpeta);
        String nombre = path.getFileName().toString();
        String sufijo = nombre.contains(" - (") ? "(RECORTADAS)" : " - (RECORTADAS)";
        return path.resolveSibling(nombre + sufijo).toString();
    }

    private static boolean esGenerado(String fileName) {
        return fileName.toUpperCase().contains(GENERADO);
    }

    private static String getDirectoryName(String directoryName){
        if(directoryName.indexOf("(NUMEROS)")>-1){
            directoryName = directoryName.replace("(NUMEROS)"," - (NUMEROS)");
        }
        return directoryName;
    }

    private static Optional<PartitureData> getPartitureDataVoice(FiltersVoice voice,
                                                                 String marchName,
                                                                 String partitureName,
                                                                 String prefix,
                                                                 String extension
    ){
        if(passFilers(partitureName,voice)){
            // las partituras de Encore van a su propio destino, con la misma estructura
            String destinationFolder = ".enc".equals(extension) ? DESTINATION_FOLDER_ENCORE : DESTINATION_FOLDER;
            return Optional.of(
                    new PartitureData(
                            getDirectoryName(destinationFolder + voice.getDestinationDirectory() + "/" + voice.getVoice()),
                            getDestinationMarchName(prefix,marchName,partitureName,extension)
                    )
            );
        }
        return Optional.empty();
    }

    private static String getDestinationMarchName(String prefix,
                                                  String marchName,
                                                  String partitureName,
                                                  String extension
    ){
        if(partitureName.contains("(")){
            return prefix + " - " +marchName + partitureName.substring(partitureName.indexOf("("));
        }
        else{
            return prefix + " - " +marchName + extension;
        }
    }

    private static Optional<String> getExtension(String fileName){
        String lowerName = fileName.toLowerCase();
        return EXTENSIONS.stream().filter(lowerName::contains).findFirst();
    }

    private static Boolean passFilers(String partituraName,
                                      FiltersVoice filters
    ){
        // para pasar los filtros tiene que cumplir todos los includes,
        // si algun exclude se cumple ya no pasara el filtro

        // includes
        // quitamos (GENERADO) para que no influya en los filtros (contiene "DO", por ejemplo)
        String nombre = partituraName.replace(GENERADO, "");
        Boolean passIncludes = filters.getIncludeFilters().stream().allMatch(nombre::contains);

        // excludes
        Boolean passExcludes = filters.getExcludeFilters().stream().anyMatch(nombre::contains);

        return Boolean.TRUE.equals(passIncludes) && Boolean.FALSE.equals(passExcludes);
    }

    private static void copiarYRenombrarArchivo(Path archivo, PartitureData partitureData) {
        //String original = archivo.getFileName().toString();
        Path destino = Paths.get(partitureData.getFolder()+"/"+partitureData.getName());

        try {
            createDirectory(partitureData.getFolder());
            Files.copy(archivo, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private static void createDirectory(String directory){
        Path rutaDirectorio = Paths.get(directory);
        // Crea el directorio si no existe
        try {
            if (!Files.exists(rutaDirectorio)) {
                Files.createDirectories(rutaDirectorio);
            }
        } catch (IOException e) {
            System.err.println("Error al crear el directorio: " + e.getMessage());
        }
    }

    public static void deleteDirectory(String directoryStr) throws IOException {
        Path directory = Paths.get(directoryStr);

        if (Files.exists(directory)) {

            Files.walkFileTree(directory, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }

    private static void aplicarRecorteMasivo(String rutaBase) throws IOException {
        Path root = Paths.get(rutaBase);
        // Usamos los núcleos disponibles (menos uno para dejar aire al sistema)
        int numHilos = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        ExecutorService executor = Executors.newFixedThreadPool(numHilos);

        // 1. CAPTURAMOS EL TIEMPO DE INICIO
        long tiempoInicio = System.currentTimeMillis();

        System.out.println(">>> Iniciando recorte masivo paralelo con " + numHilos + " hilos...");

        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                String folderName = dir.getFileName().toString().toUpperCase();
                if (folderName.contains("(RECORTADAS)") ||
                        folderName.contains("GUION") ||
                        folderName.contains("GRANDE")
                ) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                Path carpetaPadre = file.getParent();

                // descomentar esto si queremos hacer una carpeta en concreto
                //if(!carpetaPadre.toString().contains("TUBA(SI-FA)(A)")){
                /*if(!carpetaPadre.toString().contains("TUBA")){
                        return FileVisitResult.CONTINUE;
                }*/

                // las partituras (GENERADO) no se recortan
                if (file.toString().toLowerCase().endsWith(".pdf")
                        && !esGenerado(file.getFileName().toString())) {
                    if(!DIRS_TO_CROP.contains(carpetaPadre.getFileName().toString()) && !DIRS_TO_CROP.contains("ALL_DIRS")){
                        return FileVisitResult.CONTINUE;
                    }

                    //System.out.prin
                    boolean processMarch = MARCHS_TO_CROP.stream()
                            .anyMatch(item -> item.equals("ALL_MARCHS") || file.getFileName().toString().contains(item));

                    if (!processMarch) {
                        return FileVisitResult.CONTINUE;
                    }

                    Path destinoCarpeta = Paths.get(getCarpetaRecortadas(carpetaPadre.toString()));

                    try {
                        if (!Files.exists(destinoCarpeta)) {
                            Files.createDirectories(destinoCarpeta);
                        }
                        Path targetFile = destinoCarpeta.resolve(file.getFileName());

                        // PASAMOS LA TAREA AL EXECUTOR
                        executor.submit(() -> ejecutarComandoK2(file, targetFile));
                    } catch (IOException e) {
                        System.err.println("Error creando carpeta: " + e.getMessage());
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });

        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.MINUTES)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }
        // 2. CAPTURAMOS EL TIEMPO FINAL Y CALCULAMOS EN MINUTOS
        long tiempoFinal = System.currentTimeMillis();

        // Milisegundos entre (1000 ms * 60 seg)
        double minutosTotales = (tiempoFinal - tiempoInicio) / 60000.0;

        System.out.println("\n" + "=".repeat(80));
        System.out.printf(">>> [PROCESO FINALIZADO] en %.2f minutos\n", minutosTotales);
        System.out.println("=".repeat(80));
    }

    private static void ejecutarComandoK2(Path input, Path output) {
        // Generamos una subcarpeta temporal única para este hilo para evitar colisiones
        String idUnico = UUID.randomUUID().toString();
        Path tempDir = Paths.get(System.getProperty("java.io.tmpdir"), "k2_" + idUnico);
        Path tempInput = tempDir.resolve("in.pdf");
        Path tempOutput = tempDir.resolve("out.pdf");

        try {
            Files.createDirectories(tempDir);

            // 1. Copiamos el original a un nombre corto y seguro en la carpeta temporal
            Files.copy(input, tempInput, StandardCopyOption.REPLACE_EXISTING);

            ProcessBuilder pb = new ProcessBuilder(
                    K2PDFOPT_EXE,
                    "-y",
                    "-x",
                    "-ui-",
                    "-mode", "tm",
                    "-n",
                    "-ac", "-0.009",
                    "-as",
                    "-ws", "0.2",
                    "-ow", "0.2",
                    "-om", "0.2",
                    "-o", "out.pdf", // Nombre de salida fijo y corto
                    "in.pdf"         // Nombre de entrada fijo y corto
            );

            // Trabajamos dentro de la carpeta temporal aislada
            pb.directory(tempDir.toFile());

            // Evitamos que la consola se sature y bloquee el proceso
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);

            Process p = pb.start();
            p.getOutputStream().close();

            // 1. Esperamos el tiempo marcado (devuelve true si terminó, false si se acabó el tiempo)
            boolean terminado = p.waitFor(3, TimeUnit.MINUTES);

            if (terminado && p.exitValue() == 0 && Files.exists(tempOutput)) {
                // 2. Si ha terminado bien, movemos el resultado
                Files.move(tempOutput, output, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("Finalizado: " + input.toAbsolutePath());
            } else {
                if (!terminado) {
                    p.destroyForcibly(); // Si no terminó, matamos el proceso
                    System.err.println("Timeout en archivo: " + input.toAbsolutePath());
                } else {
                    System.err.println("Error (Exit Code " + p.exitValue() + ") en: " + input.toAbsolutePath());
                }
            }

        } catch (Exception e) {
            System.err.println("Fallo crítico en: " + input.toAbsolutePath() + " -> " + e.getMessage());
        } finally {
            // 3. Limpieza total de la carpeta temporal
            try {
                Files.deleteIfExists(tempInput);
                Files.deleteIfExists(tempOutput);
                Files.deleteIfExists(tempDir);
            } catch (IOException ignored) {}
        }
    }


    public static void convertirPartituras(String carpetaEntrada, String carpetaSalida) {

        if(Boolean.FALSE.equals(CONVERT_TO_MP3)){
            return;
        }

        try {
            File base = new File(BASE_DIR_ENC_TO_MP3); // donde descomprimiste el zip

            List<String> cmd = new ArrayList<>(
                    List.of(new File(base, "python\\python.exe").getAbsolutePath(),
                            new File(base, "enc2mp3.py").getAbsolutePath(),
                            carpetaEntrada, // la carpeta con las voces dentro
                            "-o", carpetaSalida,
                            "--coletilla", COLETILLA
                    )
            );

            //cmd.addAll(List.of("--tempo", "74")); // ya es el valor por defecto
            cmd.addAll(List.of("-j", "2")); // limitar nucleos; por defecto los usa todos
            //cmd.add("--musicxml"); // conservar tambien el .musicxml
            //cmd.add("--midi"); // conservar tambien el .mid
            //cmd.addAll(List.of("--excluir", "TROMBON")); // se puede repetir
            //cmd.addAll(List.of("--incluir", "GUIONES")); // recuperar una de las excluidas

            if (MARCHS_TO_CONVERT_TO_MP3.size()>0) {
                for (String march:MARCHS_TO_CONVERT_TO_MP3) {
                    cmd.addAll(List.of("--marcha", march));
                }
            }

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(base); // busca sus herramientas aqui
            pb.environment().put("PYTHONIOENCODING", "utf-8"); // para las enes y acentos
            pb.redirectErrorStream(true);

            Process p = pb.start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = r.readLine()) != null) {
                    System.out.println(linea); // "4845 convertidos, 46 fallos"
                }
            }


            int codigo = p.waitFor(); // 0 = termino bien


            if (codigo != 0) throw new IllegalStateException("enc2mp3 fallo: " + codigo);

            Path fallos = Paths.get(carpetaSalida, "fallos.txt"); // no se pudieron convertir
            Path revisar = Paths.get(carpetaSalida, "revisar.txt"); // salen, pero con algo raro

            if (Files.exists(fallos)) {
                for (String l : Files.readAllLines(fallos, StandardCharsets.UTF_8)) {
                    String[] c = l.split("\t"); // ruta <TAB> motivo
                    System.out.println("no convertida: " + c[0] + " -> " + c[1]);
                }
            }
        }
        catch (Exception e){
            System.out.println("Error al convertir a Mp3: \n"+e.getMessage());
        }

    }

}