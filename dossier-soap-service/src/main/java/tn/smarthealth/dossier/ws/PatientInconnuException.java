package tn.smarthealth.dossier.ws;

import jakarta.xml.ws.WebFault;

/** Renvoyee au client sous forme de SOAP Fault. */
@WebFault(name = "PatientInconnu")
public class PatientInconnuException extends Exception {
    public PatientInconnuException(String identifiant) {
        super("Aucun dossier certifie pour le patient " + identifiant);
    }
}
