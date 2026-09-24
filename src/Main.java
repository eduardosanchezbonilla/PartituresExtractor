import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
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

    private static final List<String> DIRS_TO_CROP = List.of(
            "ALL_DIRS"//, // si tiene esto se incluiran all directories
            //"1CORNETA(APOYO)"
    );

    private static final List<String> MARCHS_TO_CROP = List.of(
            //"ALL_MARCHS" // si tiene esto se incluiran all marchs
            //"SACRA EXPIRACION",
            //"DEVOCION"
            //"Y TU, ESTRELLA"
           // "EGO SUM",
          //  "NOTAS LARGAS RESPIRACION",
          //  "FLEXIBILIDAD",
          //  "FLEXIBILIDAD2",
          //  "VARIOS",
          //  "VARIOS2",
          //  "PRECISION",
            // "PICADOS",
           "CONSUELO GITANO"
    );

    public static void main(String[] args) throws IOException {

        // eliminamos y creamos el directorio de destino
        deleteDirectory(DESTINATION_FOLDER);
        createDirectory(DESTINATION_FOLDER);
        deleteDirectory(DESTINATION_FOLDER_ENCORE);
        createDirectory(DESTINATION_FOLDER_ENCORE);

        // recorremos los directorios de origen
        for(OriginFolder originFolder:ORIGINS_FOLDER) {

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

        // 3. POST-PROCESADO: Una vez que todos los archivos están en sus carpetas de destino...
        System.out.println(">>> Organización completada. Iniciando recorte masivo paralelo...");

        // Llamamos al método que recorre la estructura creada y genera las carpetas "RECORTADO"
        aplicarRecorteMasivo(DESTINATION_FOLDER);

        System.out.println(">>> [PROCESO FINALIZADO CON ÉXITO]");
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
                            destinationFolder + voice.getDestinationDirectory() + "/" + voice.getVoice(),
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
        Boolean passIncludes = filters.getIncludeFilters().stream().allMatch(partituraName::contains);

        // excludes
        Boolean passExcludes = filters.getExcludeFilters().stream().anyMatch(partituraName::contains);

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
                if (file.toString().toLowerCase().endsWith(".pdf")) {
                    Path carpetaPadre = file.getParent();
                    if(!DIRS_TO_CROP.contains(carpetaPadre.getFileName().toString()) && !DIRS_TO_CROP.contains("ALL_DIRS")){
                        return FileVisitResult.CONTINUE;
                    }

                    //System.out.prin
                    boolean processMarch = MARCHS_TO_CROP.stream()
                            .anyMatch(item -> item.equals("ALL_MARCHS") || file.getFileName().toString().contains(item));

                    if (!processMarch) {
                        return FileVisitResult.CONTINUE;
                    }

                    Path destinoCarpeta = carpetaPadre.resolveSibling(carpetaPadre.getFileName().toString() + "(RECORTADAS)");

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

}