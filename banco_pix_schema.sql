--
-- PostgreSQL database dump
--

-- Dumped from database version 19.0
-- Dumped by pg_dump version 19.0

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: chaves_pix; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chaves_pix (
    id integer NOT NULL,
    conta_numero character varying(20) NOT NULL,
    chave character varying(255) NOT NULL,
    tipo character varying(20) NOT NULL,
    data_criacao timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    suspensa boolean DEFAULT false NOT NULL,
    CONSTRAINT chaves_pix_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['CPF'::character varying, 'CNPJ'::character varying, 'EMAIL'::character varying, 'TELEFONE'::character varying, 'ALEATORIA'::character varying])::text[])))
);


--
-- Name: chaves_pix_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.chaves_pix ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.chaves_pix_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: contas; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.contas (
    numero_conta character varying(20) NOT NULL,
    usuario_id integer NOT NULL,
    saldo numeric(15,2) DEFAULT 0.00 NOT NULL,
    bloqueada boolean DEFAULT false NOT NULL,
    CONSTRAINT contas_saldo_check CHECK ((saldo >= (0)::numeric))
);


--
-- Name: contatos; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.contatos (
    usuario_id integer NOT NULL,
    contato_id integer NOT NULL,
    CONSTRAINT contatos_check CHECK ((usuario_id <> contato_id))
);


--
-- Name: historico_logins; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.historico_logins (
    id integer NOT NULL,
    usuario_id integer,
    id_tentado character varying(140),
    sucesso boolean NOT NULL,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

--
-- Name: historico_atividades; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.historico_atividades (
    id integer NOT NULL,
    usuario_id integer NOT NULL,
    tipo_atividade character varying(100) NOT NULL,
    descricao text,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

--
-- Name: historico_logins_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.historico_logins ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.historico_logins_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: historico_atividades_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.historico_atividades ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.historico_atividades_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);

--
-- Name: notificacoes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notificacoes (
    id integer NOT NULL,
    usuario_id integer,
    mensagem text NOT NULL,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    lida boolean DEFAULT false NOT NULL
);


--
-- Name: notificacoes_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.notificacoes ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.notificacoes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: transacoes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transacoes (
    id integer NOT NULL,
    conta_origem character varying(20),
    conta_destino character varying(20),
    valor numeric(15,2) NOT NULL,
    tipo character varying(20) NOT NULL,
    status character varying(20) DEFAULT 'CONCLUIDA'::character varying NOT NULL,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_status_transacao CHECK (((status)::text = ANY ((ARRAY['PENDENTE'::character varying, 'CONCLUIDA'::character varying, 'CANCELADA'::character varying, 'ESTORNADA'::character varying])::text[]))),
    CONSTRAINT transacoes_check CHECK (((conta_origem IS NOT NULL) OR (conta_destino IS NOT NULL))),
    CONSTRAINT transacoes_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['DEPOSITO'::character varying, 'SAQUE'::character varying, 'PIX'::character varying])::text[]))),
    CONSTRAINT transacoes_valor_check CHECK ((valor > (0)::numeric))
);


--
-- Name: transacoes_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.transacoes ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.transacoes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: usuarios; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.usuarios (
    id integer NOT NULL,
    nome character varying(150) NOT NULL,
    cpf character varying(11) NOT NULL,
    email character varying(150),
    telefone character varying(11),
    senha_hash character varying(255),
    ativo boolean NOT NULL DEFAULT TRUE
);


--
-- Name: usuarios_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.usuarios ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.usuarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: chaves_pix chaves_pix_chave_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chaves_pix
    ADD CONSTRAINT chaves_pix_chave_key UNIQUE (chave);


--
-- Name: chaves_pix chaves_pix_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chaves_pix
    ADD CONSTRAINT chaves_pix_pkey PRIMARY KEY (id);


--
-- Name: contas contas_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contas
    ADD CONSTRAINT contas_pkey PRIMARY KEY (numero_conta);


--
-- Name: contatos contatos_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contatos
    ADD CONSTRAINT contatos_pkey PRIMARY KEY (usuario_id, contato_id);


--
-- Name: historico_logins historico_logins_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.historico_logins
    ADD CONSTRAINT historico_logins_pkey PRIMARY KEY (id);


--
-- Name: historico_atividades historico_atividades_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.historico_atividades
    ADD CONSTRAINT historico_atividades_pkey PRIMARY KEY (id);

--
-- Name: notificacoes notificacoes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificacoes
    ADD CONSTRAINT notificacoes_pkey PRIMARY KEY (id);


--
-- Name: transacoes transacoes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacoes
    ADD CONSTRAINT transacoes_pkey PRIMARY KEY (id);


--
-- Name: usuarios usuarios_cpf_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_cpf_key UNIQUE (cpf);


--
-- Name: usuarios usuarios_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (id);


--
-- Name: chaves_pix chaves_pix_conta_numero_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chaves_pix
    ADD CONSTRAINT chaves_pix_conta_numero_fkey FOREIGN KEY (conta_numero) REFERENCES public.contas(numero_conta);


--
-- Name: contas contas_usuario_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contas
    ADD CONSTRAINT contas_usuario_id_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: contatos contatos_contato_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contatos
    ADD CONSTRAINT contatos_contato_id_fkey FOREIGN KEY (contato_id) REFERENCES public.usuarios(id);


--
-- Name: contatos contatos_usuario_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contatos
    ADD CONSTRAINT contatos_usuario_id_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: historico_logins historico_logins_usuario_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.historico_logins
    ADD CONSTRAINT historico_logins_usuario_id_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: historico_atividades historico_atividades_usuario_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.historico_atividades
    ADD CONSTRAINT historico_atividades_usuario_id_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);

--
-- Name: notificacoes notificacoes_usuario_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notificacoes
    ADD CONSTRAINT notificacoes_usuario_id_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: transacoes transacoes_conta_destino_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacoes
    ADD CONSTRAINT transacoes_conta_destino_fkey FOREIGN KEY (conta_destino) REFERENCES public.contas(numero_conta);


--
-- Name: transacoes transacoes_conta_origem_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transacoes
    ADD CONSTRAINT transacoes_conta_origem_fkey FOREIGN KEY (conta_origem) REFERENCES public.contas(numero_conta);


--
-- PostgreSQL database dump complete
--

