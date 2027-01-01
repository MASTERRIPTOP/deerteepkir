from df.enhance import enhance, init_df, load_audio, save_audio
model, state, _ = init_df(); a, _ = load_audio("voice.wav", sr=state.sr()); save_audio("out/clean.wav", enhance(model, state, a), state.sr()); save_audio("out/clean12.wav", enhance(model, state, a, atten_lim_db=12), state.sr()); print("ok")
