package com.smartnotes.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CambioVersion {

    private String campo;
    private String anterior;
    private String nuevo;
    private boolean cambio;
}