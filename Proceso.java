public class Proceso {
    public String nombre;
    public int llegada;
    public int memAsignada;
    public int duracion;
    public int finEjecucion;

    public Proceso(String nombre, int llegada, int memRequerida, int duracion, int unidadMinima) {
        this.nombre = nombre;
        this.llegada = llegada;
        // Redondear hacia arriba al múltiplo de 100 más cercano
        this.memAsignada = (int) (Math.ceil((double) memRequerida / unidadMinima) * unidadMinima);
        this.duracion = duracion;
        this.finEjecucion = -1;
    }
}