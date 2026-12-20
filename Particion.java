public class Particion {
    public int inicio;
    public int tamano;
    public String estado; // Nombre del proceso (ej. "P1") o "hueco"

    public Particion(int inicio, int tamano, String estado) {
        this.inicio = inicio;
        this.tamano = tamano;
        this.estado = estado;
    }

    public boolean esHueco() {
        return this.estado.equals("hueco");
    }

    @Override
    public String toString() {
        return "[" + inicio + " " + estado + " " + tamano + "]";
    }
}