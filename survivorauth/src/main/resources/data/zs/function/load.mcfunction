# Zumbi Survival: criação dos placares
scoreboard objectives add zs_sede dummy
scoreboard objectives add zs_sedet dummy
scoreboard objectives add zs_frio dummy
scoreboard objectives add zs_calor dummy
scoreboard objectives add zs_fq dummy
scoreboard objectives add zs_fd dummy
scoreboard objectives add zs_sangue dummy
scoreboard objectives add zs_tmp dummy
scoreboard objectives add zs_n1 dummy
scoreboard objectives add zs_n2 dummy
scoreboard objectives add zs_tick dummy
scoreboard objectives add zs_morte deathCount
scoreboard objectives add zs_usou minecraft.used:minecraft.carrot_on_a_stick
scoreboard objectives add zs_infec dummy
scoreboard objectives add zs_horda dummy
scoreboard objectives add zs_ip dummy
scoreboard objectives add zs_hr dummy
scoreboard objectives add zs_perna dummy
scoreboard objectives add zs_hp health
scoreboard objectives add zs_quente dummy
scoreboard objectives add zs_rad dummy
scoreboard objectives add zs_fome food
scoreboard objectives add zs_quebra dummy
scoreboard players set #2 zs_tmp 2
scoreboard players set #3 zs_tmp 3
scoreboard players set #10 zs_tmp 10
scoreboard players set #60 zs_tmp 60
scoreboard players set #30 zs_tmp 30
scoreboard players set #100 zs_tmp 100
# funções estilo DayZ (gen/gerar_dayz.py)
scoreboard objectives add zs_molhado dummy
scoreboard objectives add zs_doenca dummy
scoreboard objectives add zs_desm dummy
scoreboard objectives add zs_morf dummy
scoreboard objectives add zs_resp dummy
scoreboard objectives add zs_tala minecraft.used:minecraft.warped_fungus_on_a_stick
scoreboard objectives add zs_corr minecraft.custom:minecraft.sprint_one_cm
gamerule keepInventory false
scoreboard objectives add zs_larg trigger
scoreboard objectives add zs_lw dummy
scoreboard players set #4 zs_tmp 4

# Atmosfera de sobrevivencia: noite permanente e clima normal (ciclo natural)
function zs:clima/ativar
