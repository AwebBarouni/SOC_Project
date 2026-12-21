package com.smarthealth.soap.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/** Comparaison de la prise en charge de deux actes pour un meme patient. */
@XmlRootElement(name = "comparaisonGaranties")
@XmlAccessorType(XmlAccessType.FIELD)
public class ComparaisonGaranties {
    public String patientId;
    public FeuilleDeSoins simulationA;
    public FeuilleDeSoins simulationB;
    public double differencePartPatient;   // A - B
    public String conclusion;

    public ComparaisonGaranties() {
    }
}
