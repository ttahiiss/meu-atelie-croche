package com.atelie;

import java.util.List;

public class CalculoPreco {

    public static double custoFios(List<FioUsado> fios) {
        double total = 0;
        for (FioUsado f : fios) {
            total += f.custo();
        }
        return total;
    }

    public static double custoMateriais(List<Material> materiais) {
        double total = 0;
        for (Material m : materiais) {
            total += m.getValor();
        }
        return total;
    }

    public static double custoTempo(Integer minutos, double valorHora) {
        if (minutos == null) {
            return 0;
        }
        return minutos / 60.0 * valorHora;
    }

    public static double minimo(List<FioUsado> fios, List<Material> materiais,
                                Integer minutos, double valorHora) {
        return custoFios(fios) + custoMateriais(materiais) + custoTempo(minutos, valorHora);
    }

    public static double sugerido(double minimo, double margem) {
        return minimo * (1 + margem / 100);
    }
}