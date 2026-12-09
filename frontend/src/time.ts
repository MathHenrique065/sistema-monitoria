const MESES_CURTOS = [
  'JAN',
  'FEV',
  'MAR',
  'ABR',
  'MAI',
  'JUN',
  'JUL',
  'AGO',
  'SET',
  'OUT',
  'NOV',
  'DEZ',
];

const MESES_MINUSCULOS = [
  'jan',
  'fev',
  'mar',
  'abr',
  'mai',
  'jun',
  'jul',
  'ago',
  'set',
  'out',
  'nov',
  'dez',
];

const DIAS_SEMANA = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];

export const FUSOS_COMUNS = [
  'America/Fortaleza',
  'America/Sao_Paulo',
  'America/Recife',
  'America/Bahia',
  'America/Belem',
  'America/Manaus',
  'America/Cuiaba',
  'America/Porto_Velho',
  'America/Rio_Branco',
  'America/Noronha',
  'UTC',
];

function getZonedParts(instantIso: string, timeZone: string) {
  const date = new Date(instantIso);
  const tz = safeTimeZone(timeZone);
  const formatter = new Intl.DateTimeFormat('en-US', {
    timeZone: tz,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    weekday: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });
  const parts = formatter.formatToParts(date);
  const map: Record<string, string> = {};
  for (const p of parts) {
    map[p.type] = p.value;
  }
  const weekdayMap: Record<string, number> = {
    Sun: 0,
    Mon: 1,
    Tue: 2,
    Wed: 3,
    Thu: 4,
    Fri: 5,
    Sat: 6,
  };
  const hour = map.hour === '24' ? '00' : map.hour;
  return {
    year: Number(map.year),
    monthIndex: Number(map.month) - 1,
    day: map.day,
    dayNum: Number(map.day),
    weekdayIndex: weekdayMap[map.weekday] ?? 0,
    hour,
    minute: map.minute,
  };
}

export function safeTimeZone(tz?: string): string {
  if (!tz) return 'America/Fortaleza';
  try {
    Intl.DateTimeFormat(undefined, { timeZone: tz });
    return tz;
  } catch {
    return 'America/Fortaleza';
  }
}

export function formatBadgeDate(instantIso: string, timeZone: string): {
  dia: string;
  mes: string;
} {
  const p = getZonedParts(instantIso, timeZone);
  return {
    dia: String(p.dayNum).padStart(2, '0'),
    mes: MESES_CURTOS[p.monthIndex] ?? '',
  };
}

export function formatTimeRange(inicioIso: string, fimIso: string, timeZone: string): string {
  const ini = getZonedParts(inicioIso, timeZone);
  const fim = getZonedParts(fimIso, timeZone);
  return `${ini.hour}:${ini.minute}–${fim.hour}:${fim.minute}`;
}

/**
 * Formata no padrão "Ter, 15 dez · 19:00–20:00" no fuso horário da turma (tela T09).
 */
export function formatEncontroDateTimeLong(
  inicioIso: string,
  fimIso: string,
  timeZone: string,
): string {
  const ini = getZonedParts(inicioIso, timeZone);
  const fim = getZonedParts(fimIso, timeZone);
  const diaSemana = DIAS_SEMANA[ini.weekdayIndex] ?? '';
  const mes = MESES_MINUSCULOS[ini.monthIndex] ?? '';
  return `${diaSemana}, ${ini.dayNum} ${mes} · ${ini.hour}:${ini.minute}–${fim.hour}:${fim.minute}`;
}

/**
 * Converte uma data YYYY-MM-DD e horário HH:mm interpretados no fuso IANA da turma
 * para uma string Instant UTC ISO-8601 exata.
 */
export function zonedDateTimeToInstantIso(
  dateYmd: string,
  timeHm: string,
  timeZone: string,
): string {
  const [y, m, d] = dateYmd.split('-').map(Number);
  const [hh, mm] = timeHm.split(':').map(Number);
  const tz = safeTimeZone(timeZone);

  // Estimativa inicial assumindo UTC
  const utcGuess = Date.UTC(y, m - 1, d, hh, mm, 0, 0);

  const getOffsetMs = (epochMs: number) => {
    const dtf = new Intl.DateTimeFormat('en-US', {
      timeZone: tz,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    });
    const parts = dtf.formatToParts(new Date(epochMs));
    const map: Record<string, string> = {};
    for (const p of parts) map[p.type] = p.value;
    const h = map.hour === '24' ? 0 : Number(map.hour);
    const asUtc = Date.UTC(
      Number(map.year),
      Number(map.month) - 1,
      Number(map.day),
      h,
      Number(map.minute),
      Number(map.second),
    );
    return asUtc - epochMs;
  };

  const offset1 = getOffsetMs(utcGuess);
  const refined = utcGuess - offset1;
  const offset2 = getOffsetMs(refined);
  return new Date(utcGuess - offset2).toISOString();
}

export function getInitials(nome?: string): string {
  if (!nome) return '?';
  const parts = nome
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return '?';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}
