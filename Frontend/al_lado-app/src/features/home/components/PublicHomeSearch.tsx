'use client';

import { createContext, useContext, useMemo, useState, type ReactNode } from 'react';
import Link from 'next/link';
import { useQuery } from '@tanstack/react-query';
import {
  ArrowDown,
  BriefcaseBusiness,
  ChevronDown,
  Hammer,
  Leaf,
  MapPin,
  Monitor,
  PaintRoller,
  Search,
  Wrench,
  Zap,
} from 'lucide-react';
import { oportunidadesService } from '@/features/oportunidades/services/oportunidadService';
import { primary, secondary } from './publicHomeStyles';

/*
 * Partes interactivas de la portada pública (#100 / AL-FE-011): la búsqueda del héroe,
 * los filtros por especialidad y la lista de oportunidades. Comparten un único estado
 * de búsqueda; el resto de la portada (`PublicHome.tsx`) es de servidor.
 */

const categories = [
  { name: 'Electricidad', icon: Zap },
  { name: 'Plomería', icon: Wrench },
  { name: 'Pintura', icon: PaintRoller },
  { name: 'Jardinería', icon: Leaf },
  { name: 'Carpintería', icon: Hammer },
  { name: 'Tecnología', icon: Monitor },
];
const normalize = (value: string) =>
  value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();

function usePublicSearchState() {
  const [search, setSearch] = useState('');
  const [location, setLocation] = useState('');
  const [category, setCategory] = useState('');
  const [limit, setLimit] = useState(6);
  const query = useQuery({
    queryKey: ['public-oportunidades'],
    queryFn: () => oportunidadesService.listarPublicas(),
    staleTime: 60000,
    retry: 1,
  });
  const filtered = useMemo(
    () =>
      (query.data?.content ?? [])
        .filter(
          (o) =>
            o.activa &&
            (!search ||
              normalize(
                [o.titulo, o.contenido, ...(o.etiquetas ?? []).map((e) => e.nombre)].join(
                  ' ',
                ),
              ).includes(normalize(search.trim()))) &&
            (!location ||
              normalize(o.ubicacion ?? '').includes(normalize(location.trim()))) &&
            (!category ||
              o.etiquetas?.some((e) => normalize(e.nombre) === normalize(category))),
        )
        .sort((a, b) => (b.fechaCreacion ?? '').localeCompare(a.fechaCreacion ?? '')),
    [query.data, search, location, category],
  );
  const scrollToJobs = () =>
    document.getElementById('oportunidades')?.scrollIntoView({
      behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches
        ? 'instant'
        : 'smooth',
      block: 'start',
    });
  return {
    search,
    setSearch,
    location,
    setLocation,
    category,
    setCategory,
    limit,
    setLimit,
    query,
    filtered,
    scrollToJobs,
  };
}

const PublicSearchContext = createContext<ReturnType<typeof usePublicSearchState> | null>(
  null,
);

function usePublicSearch() {
  const value = useContext(PublicSearchContext);
  if (!value) throw new Error('La búsqueda pública requiere PublicSearchProvider.');
  return value;
}

/** Estado compartido por la búsqueda, los filtros y la lista de la portada pública. */
export function PublicSearchProvider({ children }: { children: ReactNode }) {
  const value = usePublicSearchState();
  return (
    <PublicSearchContext.Provider value={value}>{children}</PublicSearchContext.Provider>
  );
}

/** Formulario de búsqueda del héroe (oficio y barrio). */
export function HeroSearchForm() {
  const { search, setSearch, location, setLocation, setLimit, scrollToJobs } =
    usePublicSearch();
  return (
    <form
      role="search"
      aria-label="Buscar oportunidades"
      onSubmit={(e) => {
        e.preventDefault();
        setLimit(6);
        scrollToJobs();
      }}
      className="mt-9 rounded-2xl border border-allado-border bg-allado-card p-3"
    >
      <div className="grid gap-3 sm:grid-cols-[1fr_1fr_auto]">
        <label className="flex min-w-0 items-center gap-2 rounded-lg px-2">
          <Search size={18} className="shrink-0 text-allado-yellow" />
          <span className="sr-only">Oficio o trabajo</span>
          <input
            className="w-full min-w-0 bg-transparent py-2 text-sm text-white placeholder:text-zinc-400 focus:outline-none focus-visible:ring-2 focus-visible:ring-allado-yellow"
            placeholder="¿Cuál es tu oficio?"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setLimit(6);
            }}
          />
        </label>
        <label className="flex min-w-0 items-center gap-2 rounded-lg border-t border-allado-border px-2 sm:border-l sm:border-t-0">
          <MapPin size={18} className="shrink-0 text-zinc-500" />
          <span className="sr-only">Barrio o ciudad</span>
          <input
            className="w-full min-w-0 bg-transparent py-2 text-sm text-white placeholder:text-zinc-400 focus:outline-none focus-visible:ring-2 focus-visible:ring-allado-yellow"
            placeholder="Barrio o ciudad"
            value={location}
            onChange={(e) => {
              setLocation(e.target.value);
              setLimit(6);
            }}
          />
        </label>
        <button type="submit" className={`${primary} px-5`}>
          Buscar
        </button>
      </div>
    </form>
  );
}

/** Botones de especialidad: filtran la lista y llevan hasta ella. */
export function CategoryFilter() {
  const { category, setCategory, setLimit, scrollToJobs } = usePublicSearch();
  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
      {categories.map((c) => (
        <button
          key={c.name}
          aria-pressed={category === c.name}
          onClick={() => {
            setCategory(category === c.name ? '' : c.name);
            setLimit(6);
            scrollToJobs();
          }}
          className={`group flex items-center gap-3 rounded-xl border p-4 text-sm transition focus-visible:outline-2 focus-visible:outline-allado-yellow ${category === c.name ? 'border-allado-yellow bg-allado-yellow/10 text-allado-yellow' : 'border-allado-border bg-allado-card/50 text-zinc-300 hover:border-allado-yellow/50'}`}
        >
          <c.icon size={20} className="shrink-0 text-allado-yellow" />
          {c.name}
        </button>
      ))}
    </div>
  );
}

/** Resultados, estados de carga/error/vacío y paginación de las oportunidades públicas. */
export function PublicOpportunities() {
  const {
    search,
    setSearch,
    location,
    setLocation,
    category,
    setCategory,
    limit,
    setLimit,
    query,
    filtered,
  } = usePublicSearch();
  return (
    <>
      {(search || location || category) && (
        <div className="flex flex-wrap items-center gap-3 text-sm text-zinc-400">
          <p aria-live="polite">
            {filtered.length} resultados {category && `en ${category}`}{' '}
            {location && `· ${location}`}
          </p>
          <button
            onClick={() => {
              setSearch('');
              setLocation('');
              setCategory('');
              setLimit(6);
            }}
            className="text-allado-yellow underline underline-offset-4"
          >
            Limpiar filtros
          </button>
        </div>
      )}
      {query.isPending ? (
        <div role="status" className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          <span className="sr-only">Buscando oportunidades…</span>
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-60 animate-pulse rounded-2xl bg-allado-card" />
          ))}
        </div>
      ) : query.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-allado-border bg-allado-card p-8"
        >
          <h3 className="font-bold">No pudimos cargar las oportunidades.</h3>
          <p className="mt-2 text-sm text-zinc-400">
            Podés crear tu perfil mientras tanto o volver a intentarlo.
          </p>
          <button
            onClick={() => void query.refetch()}
            className="mt-4 text-sm font-semibold text-allado-yellow"
          >
            Reintentar →
          </button>
        </div>
      ) : !filtered.length ? (
        <div className="rounded-2xl border border-dashed border-allado-border px-6 py-12 text-center">
          <Search className="mx-auto mb-4 text-zinc-500" size={28} />
          <h3 className="text-lg font-semibold">
            {search || location || category
              ? 'Todavía no encontramos coincidencias.'
              : 'Las próximas oportunidades se van a ver acá.'}
          </h3>
          <p className="mx-auto mt-2 max-w-md text-sm leading-relaxed text-zinc-400">
            {search || location || category
              ? 'Probá con otro oficio o una zona más amplia.'
              : 'Creá tu perfil para estar listo cuando aparezca un trabajo para vos.'}
          </p>
        </div>
      ) : (
        <div className="grid items-start gap-4 md:grid-cols-2 lg:grid-cols-3">
          {filtered.slice(0, limit).map((o) => (
            <article
              key={o.id}
              className="rounded-2xl border border-allado-border bg-allado-card p-6 transition hover:border-zinc-600"
            >
              <div className="mb-5 flex items-center justify-between gap-2">
                <span className="rounded-full bg-allado-yellow/10 px-3 py-1 text-[11px] font-semibold text-allado-yellow">
                  {o.etiquetas?.[0]?.nombre || 'Trabajo local'}
                </span>
                <BriefcaseBusiness size={18} className="text-zinc-500" />
              </div>
              <h3 className="text-lg font-bold leading-snug">{o.titulo}</h3>
              <p className="mt-3 flex items-center gap-1.5 text-xs text-zinc-400">
                <MapPin size={14} />
                {o.ubicacion || 'Ubicación a convenir'}
              </p>
              <p className="mt-4 line-clamp-2 text-sm leading-relaxed text-zinc-400">
                {o.contenido}
              </p>
              <p className="mt-4 text-sm font-semibold text-white">
                {o.rangoSalarial || 'Presupuesto a convenir'}
              </p>
              <details className="group mt-5 border-t border-allado-border pt-4">
                <summary className="flex cursor-pointer list-none items-center justify-between text-sm font-semibold text-allado-yellow [&::-webkit-details-marker]:hidden">
                  Ver oportunidad{' '}
                  <ChevronDown size={16} className="transition group-open:rotate-180" />
                </summary>
                <div className="mt-4 space-y-4">
                  <p className="whitespace-pre-wrap break-words text-sm leading-relaxed text-zinc-300">
                    {o.contenido}
                  </p>
                  <p className="text-xs text-zinc-500">
                    {o.modalidad === 'HIBRIDO'
                      ? 'Híbrido'
                      : o.modalidad === 'REMOTO'
                        ? 'Remoto'
                        : 'Presencial'}
                    {o.fechaCreacion &&
                      ` · Publicada el ${new Date(o.fechaCreacion).toLocaleDateString('es-AR')}`}
                  </p>
                  <Link
                    className={`${primary} w-full px-3`}
                    href="/register?rol=TRABAJADOR"
                  >
                    Crear cuenta para postularme
                  </Link>
                  <p className="text-center text-xs text-zinc-500">
                    ¿Ya tenés cuenta?{' '}
                    <Link href="/login" className="text-zinc-300 underline">
                      Ingresá
                    </Link>
                  </p>
                </div>
              </details>
            </article>
          ))}
        </div>
      )}
      {!query.isPending && !query.isError && filtered.length > limit && (
        <div className="text-center">
          <button onClick={() => setLimit(limit + 6)} className={secondary}>
            Mostrar más oportunidades <ArrowDown size={16} />
          </button>
        </div>
      )}
    </>
  );
}
