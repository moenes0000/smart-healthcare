"""
Regles medicales : score NEWS2 simplifie + detection des seuils critiques.

NEWS2 (National Early Warning Score 2) additionne des points pour chaque constante.
Version simplifiee : on ignore l'oxygenotherapie et l'etat de conscience.
"""


def _points(valeur, bornes):
    """bornes = liste de (max_inclus, points), parcourue dans l'ordre."""
    for maximum, pts in bornes:
        if valeur <= maximum:
            return pts
    return bornes[-1][1]


def score_news2(m):
    """m = dict avec les cles frequence_respiratoire, spo2, tension_systolique, frequence_cardiaque, temperature."""
    details = {
        "frequence_respiratoire": _points(m["frequence_respiratoire"], [(8, 3), (11, 1), (20, 0), (24, 2), (999, 3)]),
        "spo2": _points(m["spo2"], [(91, 3), (93, 2), (95, 1), (100, 0)]),
        "tension_systolique": _points(m["tension_systolique"], [(90, 3), (100, 2), (110, 1), (219, 0), (999, 3)]),
        "frequence_cardiaque": _points(m["frequence_cardiaque"], [(40, 3), (50, 1), (90, 0), (110, 1), (130, 2), (999, 3)]),
        "temperature": _points(m["temperature"], [(35.0, 3), (36.0, 1), (38.0, 0), (39.0, 1), (99, 2)]),
    }
    return sum(details.values()), details


def evaluer(m):
    """
    Renvoie (niveau, score, type_alerte, message, valeur_principale).
    niveau : NORMAL, MODERE, ELEVE, CRITIQUE
    """
    score, details = score_news2(m)
    problemes = []
    if m.get("chute"):
        problemes.append(("CHUTE", "Chute detectee", 1.0))
    if m["frequence_cardiaque"] >= 131:
        problemes.append(("TACHYCARDIE", f"Pouls {m['frequence_cardiaque']:.0f}/min", m["frequence_cardiaque"]))
    if m["frequence_cardiaque"] <= 40:
        problemes.append(("BRADYCARDIE", f"Pouls {m['frequence_cardiaque']:.0f}/min", m["frequence_cardiaque"]))
    if m["spo2"] <= 91:
        problemes.append(("DETRESSE_RESPIRATOIRE", f"Oxygene {m['spo2']:.0f} %", m["spo2"]))
    if m["tension_systolique"] <= 90:
        problemes.append(("HYPOTENSION", f"Tension {m['tension_systolique']:.0f} mmHg", m["tension_systolique"]))
    if m["tension_systolique"] >= 180:
        problemes.append(("HYPERTENSION", f"Tension {m['tension_systolique']:.0f} mmHg", m["tension_systolique"]))
    if m["temperature"] >= 39.5:
        problemes.append(("HYPERTHERMIE", f"Temperature {m['temperature']:.1f} C", m["temperature"]))
    if m["frequence_respiratoire"] >= 25 or m["frequence_respiratoire"] <= 8:
        problemes.append(("DETRESSE_RESPIRATOIRE", f"Respiration {m['frequence_respiratoire']:.0f}/min", m["frequence_respiratoire"]))

    if m.get("chute") or score >= 7:
        niveau = "CRITIQUE"
    elif score >= 5 or 3 in details.values() or problemes:
        niveau = "ELEVE"
    elif score >= 1:
        niveau = "MODERE"
    else:
        niveau = "NORMAL"

    if problemes:
        type_alerte = problemes[0][0]
        valeur = problemes[0][2]
        message = ", ".join(p[1] for p in problemes) + f" - score de gravite {score}"
    else:
        type_alerte, valeur = "SCORE_NEWS2", float(score)
        message = f"Score de gravite {score}"
    return niveau, score, type_alerte, message, round(valeur, 1)
