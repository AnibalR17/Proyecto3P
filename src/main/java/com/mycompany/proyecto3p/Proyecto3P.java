/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.proyecto3p;

/**
 *
 * @author anibal
 */
public class Proyecto3P {

    public static void main(String[] args) {
        System.out.println("Hello World!");
        
            java.awt.EventQueue.invokeLater(() -> {
            new com.mycompany.proyecto3p.vista.FrmLogin().setVisible(true);
        });
    }
}
