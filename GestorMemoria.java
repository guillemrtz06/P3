import java.io.*;
import java.util.*;

public class GestorMemoria {
    private static final int MEMORIA_TOTAL = 2000;
    private static final int UNIDAD_MINIMA = 100;
    private static final String FICHERO_SALIDA = "particiones.txt";

    private List<Particion> particiones;
    private List<VentanaGrafica.RegistroEstado> historial;

    public GestorMemoria() {
        particiones = new ArrayList<>();
        particiones.add(new Particion(0, MEMORIA_TOTAL, "hueco"));
        historial = new ArrayList<>();
    }

    // Algoritmo de asignación: "mejor" (Best-Fit) o "peor" (Worst-Fit)
    public boolean asignarMemoria(Proceso p, String algoritmo) {
        int idxElegido = -1;

        for (int i = 0; i < particiones.size(); i++) {
            Particion actual = particiones.get(i);
            if (actual.esHueco() && actual.tamano >= p.memAsignada) {
                if (idxElegido == -1) {
                    idxElegido = i;
                } else if (algoritmo.equals("mejor") && actual.tamano < particiones.get(idxElegido).tamano) {
                    idxElegido = i;
                } else if (algoritmo.equals("peor") && actual.tamano > particiones.get(idxElegido).tamano) {
                    idxElegido = i;
                }
            }
        }

        if (idxElegido == -1) return false; // No cabe en ningún hueco

        Particion hueco = particiones.get(idxElegido);
        if (hueco.tamano == p.memAsignada) {
            hueco.estado = p.nombre;
        } else {
            // Dividir el hueco en [Proceso] + [Hueco sobrante]
            Particion ocupada = new Particion(hueco.inicio, p.memAsignada, p.nombre);
            Particion libre = new Particion(hueco.inicio + p.memAsignada, hueco.tamano - p.memAsignada, "hueco");
            particiones.set(idxElegido, ocupada);
            particiones.add(idxElegido + 1, libre);
        }
        return true;
    }

    // Libera un proceso y fusiona huecos adyacentes
    public void liberarMemoria(String nombreProceso) {
        for (Particion p : particiones) {
            if (p.estado.equals(nombreProceso)) {
                p.estado = "hueco";
                break;
            }
        }
        compactarHuecos();
    }

    private void compactarHuecos() {
        for (int i = 0; i < particiones.size() - 1; i++) {
            Particion actual = particiones.get(i);
            Particion siguiente = particiones.get(i + 1);
            if (actual.esHueco() && siguiente.esHueco()) {
                actual.tamano += siguiente.tamano;
                particiones.remove(i + 1);
                i--; // Volver a comprobar por si había tres huecos seguidos
            }
        }
    }

    private void guardarFotoEstado(int instante, String evento) {
        List<Particion> copia = new ArrayList<>();
        for (Particion p : particiones) {
            copia.add(new Particion(p.inicio, p.tamano, p.estado));
        }
        historial.add(new VentanaGrafica.RegistroEstado(instante, copia, evento));
    }

    public void escribirFicheroSalida() throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FICHERO_SALIDA))) {
            for (VentanaGrafica.RegistroEstado reg : historial) {
                StringBuilder sb = new StringBuilder();
                sb.append(reg.instante);
                for (Particion p : reg.particiones) {
                    sb.append(" ").append(p.toString());
                }
                pw.println(sb.toString());
            }
        }
    }

    public static List<Proceso> leerProcesos(String ruta) throws IOException {
        List<Proceso> lista = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(ruta))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                linea = linea.trim();
                if (linea.isEmpty() || linea.startsWith("#")) continue;
                String[] partes = linea.split("\\s+");
                String nombre = partes[0];
                int llegada = Integer.parseInt(partes[1]);
                int mem = Integer.parseInt(partes[2]);
                int duracion = Integer.parseInt(partes[3]);
                lista.add(new Proceso(nombre, llegada, mem, duracion, UNIDAD_MINIMA));
            }
        }
        return lista;
    }

    public void simular(List<Proceso> entrada, String algoritmo) throws IOException {
        List<Proceso> pendientes = new ArrayList<>(entrada);
        pendientes.sort(Comparator.comparingInt(p -> p.llegada));
        List<Proceso> enEjecucion = new ArrayList<>();
        List<Proceso> colaEspera = new ArrayList<>();

        int instante = 0;

        while (!pendientes.isEmpty() || !enEjecucion.isEmpty() || !colaEspera.isEmpty()) {
            boolean huboCambio = false;
            List<String> eventos = new ArrayList<>();

            // 1. Procesos que terminan en este instante
            Iterator<Proceso> itEjec = enEjecucion.iterator();
            while (itEjec.hasNext()) {
                Proceso p = itEjec.next();
                if (p.finEjecucion == instante) {
                    liberarMemoria(p.nombre);
                    itEjec.remove();
                    huboCambio = true;
                    eventos.add("Sale " + p.nombre);
                }
            }

            // 2. Procesos que llegan en este instante
            Iterator<Proceso> itPend = pendientes.iterator();
            while (itPend.hasNext()) {
                Proceso p = itPend.next();
                if (p.llegada == instante) {
                    colaEspera.add(p);
                    itPend.remove();
                }
            }

            // 3. Intentar meter procesos de la cola de espera en memoria
            Iterator<Proceso> itEspera = colaEspera.iterator();
            while (itEspera.hasNext()) {
                Proceso p = itEspera.next();
                if (asignarMemoria(p, algoritmo)) {
                    p.finEjecucion = instante + p.duracion;
                    enEjecucion.add(p);
                    itEspera.remove();
                    huboCambio = true;
                    eventos.add("Entra " + p.nombre);
                }
            }

            if (huboCambio) {
                guardarFotoEstado(instante, String.join(", ", eventos));
            }

            // Avanzar al siguiente instante donde ocurra un evento
            int siguiente = Integer.MAX_VALUE;
            for (Proceso p : pendientes) siguiente = Math.min(siguiente, p.llegada);
            for (Proceso p : enEjecucion) siguiente = Math.min(siguiente, p.finEjecucion);

            if (siguiente == Integer.MAX_VALUE || siguiente <= instante) break;
            instante = siguiente;
        }

        escribirFicheroSalida();
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String archivoEntrada = "procesos.txt";

        // Crear un fichero de ejemplo si no existe
        File f = new File(archivoEntrada);
        if (!f.exists()) {
            try (PrintWriter pw = new PrintWriter(f)) {
                pw.println("P1 0 300 4");
                pw.println("P2 1 200 2");
                pw.println("P3 2 500 3");
                pw.println("P4 3 150 2");
            } catch (IOException ignored) {}
        }

        while (true) {
            System.out.println("\n=== GESTOR DE MEMORIA (PARTICIONES DINÁMICAS) ===");
            System.out.println("Fichero actual: " + archivoEntrada);
            System.out.println("1. Peor hueco (Worst-Fit)");
            System.out.println("2. Mejor hueco (Best-Fit)");
            System.out.println("3. Cambiar fichero de entrada");
            System.out.println("4. Salir");
            System.out.print("Elige opción: ");
            String op = sc.nextLine().trim();

            if (op.equals("1") || op.equals("2")) {
                String alg = op.equals("1") ? "peor" : "mejor";
                try {
                    List<Proceso> procesos = leerProcesos(archivoEntrada);
                    GestorMemoria gestor = new GestorMemoria();
                    gestor.simular(procesos, alg);

                    System.out.println("\n[OK] Guardado en '" + FICHERO_SALIDA + "':");
                    for (VentanaGrafica.RegistroEstado reg : gestor.historial) {
                        System.out.print(reg.instante);
                        for (Particion p : reg.particiones) System.out.print(" " + p);
                        System.out.println();
                    }

                    System.out.print("\n¿Mostrar representación gráfica? (s/n): ");
                    if (sc.nextLine().trim().equalsIgnoreCase("s")) {
                        new VentanaGrafica(gestor.historial, alg, MEMORIA_TOTAL);
                    }
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
            } else if (op.equals("3")) {
                System.out.print("Ruta del fichero: ");
                archivoEntrada = sc.nextLine().trim();
            } else if (op.equals("4")) {
                break;
            }
        }
        sc.close();
    }
} 