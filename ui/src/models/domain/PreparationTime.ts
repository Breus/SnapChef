export const preparationTimes = ["MIN_0_15", "MIN_15_30", "MIN_30_45", "MIN_45_60", "HOUR_PLUS"] as const;

export type PreparationTime = (typeof preparationTimes)[number];
